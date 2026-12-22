import { Injectable } from '@angular/core';
import {
  HttpClient,
  HttpHeaders,
  HttpParams
} from '@angular/common/http';

import { Observable, forkJoin, of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';

export interface StatisticsOverview {
  success: boolean;
  year: number;

  summary: {
    totalCustomers: number | null;
    totalCaregivers: number | null;
    approvedCaregivers: number | null;
    totalBookings: number | null;
    completedBookings: number;
    pendingBookings: number;
    cancelledBookings: number;
    inProgressBookings: number;
    totalBookingValue: number | null;
    totalRevenue: number | null;
  };

  revenueByMonth: {
    month: number;
    total: number;
  }[];

  bookingsByMonth: {
    month: number;
    total: number;
  }[];

  bookingStatuses: {
    status: string;
    total: number;
  }[];

  dataWarnings: string[];
}

interface ListResult {
  success: boolean;
  rows: any[];
  warning?: string;
}

@Injectable({
  providedIn: 'root'
})
export class StatisticsService {

  private readonly apiUrl = 'http://localhost:3000/api';

  constructor(private http: HttpClient) {}

  private getHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');

    return new HttpHeaders(
      token ? { Authorization: `Bearer ${token}` } : {}
    );
  }

  getOverview(year: number): Observable<StatisticsOverview> {

    return forkJoin({
      caregivers: this.getList(
        `${this.apiUrl}/caregivers/profiles`,
        'Không tải được danh sách nhân viên chăm sóc.'
      ),

      bookings: this.getList(
        `${this.apiUrl}/bookings`,
        'Không tải được danh sách đơn đặt dịch vụ.'
      ),

      payments: this.getList(
        `${this.apiUrl}/payments`,
        'Không tải được dữ liệu thanh toán.'
      )

    }).pipe(
      map(response => {

        const caregivers = response.caregivers.rows;
        const bookings = response.bookings.rows;
        const payments = response.payments.rows;

        const warnings = [
          response.caregivers.warning,
          response.bookings.warning,
          response.payments.warning
        ].filter((item): item is string => Boolean(item));

        // Lọc đơn hàng theo năm
        const yearlyBookings = bookings.filter(item => {
          const date = item.created_at || item.scheduled_start;
          return this.getYear(date) === year;
        });

        // Đếm khách hàng không trùng lặp
        const customerIds = new Set(
          yearlyBookings
            .map(item => item.customer_id)
            .filter(id => id != null && Number(id) > 0)
            .map(id => Number(id))
        );

        // Nhân viên đã được duyệt
        const approvedCaregivers = caregivers.filter(item =>
          this.normalize(item.verification_status) === 'APPROVED'
        );

        // Chỉ lấy các giao dịch đã thanh toán
        const paidPayments = payments.filter(item =>
          this.normalize(
            item.payment_status || item.status
          ) === 'PAID'
        );

        // Kiểm tra ngày và số tiền thanh toán
        const invalidPayments = paidPayments.some(item =>
          !this.getYear(item.paid_at) ||
          item.amount == null ||
          !Number.isFinite(Number(item.amount)) ||
          Number(item.amount) < 0
        );

        const revenueAvailable =
          response.payments.success && !invalidPayments;

        if (invalidPayments) {
          warnings.push(
            'Có giao dịch đã thanh toán thiếu ngày hoặc số tiền hợp lệ.'
          );
        }

        const yearlyPayments = paidPayments.filter(item =>
          this.getYear(item.paid_at) === year
        );

        // Tổng giá trị đơn hàng
        const totalBookingValue = yearlyBookings.reduce(
          (sum, item) => sum + this.toNumber(item.total_amount),
          0
        );

        // Tổng doanh thu thực tế
        const totalRevenue = yearlyPayments.reduce(
          (sum, item) => sum + this.toNumber(item.amount),
          0
        );

        // Doanh thu theo 12 tháng
        const revenueByMonth = Array.from(
          { length: 12 },
          (_, index) => {

            const month = index + 1;

            const total = yearlyPayments
              .filter(item =>
                this.getMonth(item.paid_at) === month
              )
              .reduce(
                (sum, item) => sum + this.toNumber(item.amount),
                0
              );

            return { month, total };
          }
        );

        // Đơn hàng theo 12 tháng
        const bookingsByMonth = Array.from(
          { length: 12 },
          (_, index) => {

            const month = index + 1;

            const total = yearlyBookings.filter(item => {
              const date =
                item.created_at || item.scheduled_start;

              return this.getMonth(date) === month;
            }).length;

            return { month, total };
          }
        );

        // Đếm đơn hàng theo trạng thái
        const statusCounts = new Map<string, number>();

        yearlyBookings.forEach(item => {

          const status = this.normalize(
            item.booking_status || item.status
          ) || 'UNKNOWN';

          statusCounts.set(
            status,
            (statusCounts.get(status) || 0) + 1
          );
        });

        const bookingStatuses = Array.from(
          statusCounts,
          ([status, total]) => ({ status, total })
        );

        const countStatus = (status: string): number =>
          statusCounts.get(status) || 0;

        return {
          success: true,
          year,

          summary: {
            totalCustomers: response.bookings.success
              ? customerIds.size
              : null,

            totalCaregivers: response.caregivers.success
              ? caregivers.length
              : null,

            approvedCaregivers: response.caregivers.success
              ? approvedCaregivers.length
              : null,

            totalBookings: response.bookings.success
              ? yearlyBookings.length
              : null,

            completedBookings: countStatus('COMPLETED'),
            pendingBookings: countStatus('PENDING'),
            cancelledBookings: countStatus('CANCELLED'),
            inProgressBookings: countStatus('IN_PROGRESS'),

            totalBookingValue: response.bookings.success
              ? totalBookingValue
              : null,

            totalRevenue: revenueAvailable
              ? totalRevenue
              : null
          },

          revenueByMonth: revenueAvailable
            ? revenueByMonth
            : [],

          bookingsByMonth,
          bookingStatuses,
          dataWarnings: warnings
        };
      })
    );
  }

  // Gọi API và xử lý lỗi riêng từng service
  private getList(
    url: string,
    warning: string
  ): Observable<ListResult> {

    return this.getPage(url).pipe(
      map(rows => ({
        success: true,
        rows
      })),

      catchError(error => {
        console.error('[STATISTICS]', url, error);

        return of({
          success: false,
          rows: [],
          warning
        });
      })
    );
  }

  // Đọc danh sách, hỗ trợ API có phân trang
  private getPage(
    url: string,
    page = 1,
    limit?: number,
    previous: any[] = []
  ): Observable<any[]> {

    let params = new HttpParams();

    if (page > 1 && limit) {
      params = params
        .set('page', page)
        .set('limit', limit);
    }

    return this.http.get<any>(url, {
      headers: this.getHeaders(),
      params
    }).pipe(
      switchMap(response => {

        if (response?.success === false) {
          throw new Error('API trả về lỗi.');
        }

        const rows = this.extractArray(response);

        if (rows === null) {
          throw new Error('Dữ liệu API không đúng định dạng.');
        }

        const result = [...previous, ...rows];

        const pagination =
          response?.pagination ??
          response?.data?.pagination ??
          response?.meta?.pagination ??
          response?.meta ??
          {};

        const totalPages = Number(
          pagination.totalPages ??
          pagination.total_pages ??
          pagination.last_page ??
          0
        );

        const total = Number(
          pagination.total ??
          pagination.totalRecords ??
          pagination.totalItems ??
          response?.data?.total ??
          response?.total ??
          0
        );

        const hasNextPage = totalPages > 0
          ? page < totalPages
          : total > result.length;

        if (hasNextPage) {

          const pageSize = Number(
            pagination.limit ??
            pagination.pageSize ??
            pagination.per_page ??
            limit ??
            rows.length
          );

          if (
            rows.length === 0 ||
            !Number.isFinite(pageSize) ||
            pageSize <= 0 ||
            page >= 1000
          ) {
            throw new Error('Không thể tải đủ dữ liệu phân trang.');
          }

          return this.getPage(
            url,
            page + 1,
            pageSize,
            result
          );
        }

        // Kiểm tra API có trả đủ số bản ghi không
        if (total > 0 && result.length < total) {
          throw new Error('Danh sách dữ liệu chưa đầy đủ.');
        }

        // Tránh đếm trùng khi API trả lại cùng bản ghi
        const ids = result.map(item => item.id);

        if (
          ids.length > 0 &&
          ids.every(id => id != null) &&
          new Set(ids.map(String)).size !== ids.length
        ) {
          throw new Error('API trả về dữ liệu trùng lặp.');
        }

        return of(result);
      })
    );
  }

  // Xử lý các cấu trúc dữ liệu danh sách phổ biến
  private extractArray(response: any): any[] | null {

    const candidates = [
      response,
      response?.data,
      response?.data?.data,
      response?.data?.items,
      response?.data?.rows,
      response?.data?.records,
      response?.data?.bookings,
      response?.data?.payments,
      response?.data?.profiles,
      response?.data?.caregivers,
      response?.items,
      response?.rows,
      response?.bookings,
      response?.payments,
      response?.profiles
    ];

    return candidates.find(item => Array.isArray(item)) ?? null;
  }

  private normalize(value: any): string {
    return String(value ?? '').trim().toUpperCase();
  }

  private toNumber(value: any): number {
    const number = Number(value);

    return Number.isFinite(number) ? number : 0;
  }

  private getYear(value: any): number {

    if (!value) return 0;

    if (typeof value === 'string') {
      const match = value.match(/^(\d{4})-(\d{2})-(\d{2})/);

      if (match) return Number(match[1]);
    }

    const date = new Date(value);

    return Number.isNaN(date.getTime())
      ? 0
      : date.getFullYear();
  }

  private getMonth(value: any): number {

    if (!value) return 0;

    if (typeof value === 'string') {
      const match = value.match(/^(\d{4})-(\d{2})-(\d{2})/);

      if (match) return Number(match[2]);
    }

    const date = new Date(value);

    return Number.isNaN(date.getTime())
      ? 0
      : date.getMonth() + 1;
  }
}