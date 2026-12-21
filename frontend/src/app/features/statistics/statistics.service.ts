
import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, forkJoin, of } from 'rxjs';
import { catchError, map } from 'rxjs/operators';

export interface StatisticsOverview {
  success: boolean;
  year: number;

  summary: {
    totalCustomers: number;
    totalCaregivers: number;
    approvedCaregivers: number;
    totalBookings: number;
    completedBookings: number;
    pendingBookings: number;
    cancelledBookings: number;
    inProgressBookings: number;
    totalBookingValue: number;
    totalRevenue: number;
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

@Injectable({
  providedIn: 'root'
})
export class StatisticsService {

  private readonly authUrl =
    'http://localhost:3001/api/auth';

  private readonly bookingUrl =
    'http://localhost:3006/api/bookings';

  private readonly paymentUrl =
    'http://localhost:3009/api/payments';

  constructor(private http: HttpClient) {}

  getOverview(year: number): Observable<StatisticsOverview> {

    const token = localStorage.getItem('token');

    const headers = new HttpHeaders(
      token ? { Authorization: `Bearer ${token}` } : {}
    );

    const warnings: string[] = [];

    return forkJoin({

      // 1. Khách hàng
      customers: this.http.get<any>(
        `${this.authUrl}/admin/accounts?role=CUSTOMER`,
        { headers }
      ).pipe(
        catchError(error => {
          console.error('[STATISTICS] Customers API error:', error);
          warnings.push('Không tải được dữ liệu khách hàng.');
          return of({ success: false, data: [] });
        })
      ),

      // 2. Đơn đặt dịch vụ
      bookings: this.http.get<any>(
        this.bookingUrl,
        { headers }
      ).pipe(
        catchError(error => {
          console.error('[STATISTICS] Bookings API error:', error);
          warnings.push('Không tải được dữ liệu đơn đặt dịch vụ.');
          return of({ success: false, data: [] });
        })
      ),

      // 3. Thanh toán
      payments: this.http.get<any>(
        this.paymentUrl,
        { headers }
      ).pipe(
        catchError(error => {
          console.error('[STATISTICS] Payments API error:', error);

          warnings.push(
            'Không tải được dữ liệu thanh toán. Doanh thu chưa được cập nhật.'
          );

          return of({ success: false, data: [] });
        })
      )

    }).pipe(

      map(response => {

        const customers =
          this.extractArray(response.customers);

        const bookings =
          this.extractArray(response.bookings);

        const payments =
          this.extractArray(response.payments);

        // Lọc đơn hàng theo năm
        const yearlyBookings = bookings.filter(item => {

          const date =
            item.created_at ||
            item.scheduled_start;

          return this.getYear(date) === year;
        });

        // Chỉ lấy giao dịch PAID trong năm được chọn
        const yearlyPayments = payments.filter(item => {

          const status = this.normalize(
            item.payment_status
          );

          const date =
            item.paid_at ||
            item.created_at;

          return (
            status === 'PAID' &&
            this.getYear(date) === year
          );
        });

        // Tổng giá trị đơn hàng
        const totalBookingValue = yearlyBookings.reduce(
          (sum, item) =>
            sum + this.toNumber(item.total_amount),
          0
        );

        // Tổng doanh thu đã thanh toán
        const totalRevenue = yearlyPayments.reduce(
          (sum, item) =>
            sum + this.toNumber(item.amount),
          0
        );

        // Doanh thu từng tháng
        const revenueByMonth = Array.from(
          { length: 12 },
          (_, index) => {

            const month = index + 1;

            const total = yearlyPayments
              .filter(item => {

                const date =
                  item.paid_at ||
                  item.created_at;

                return this.getMonth(date) === month;
              })
              .reduce(
                (sum, item) =>
                  sum + this.toNumber(item.amount),
                0
              );

            return { month, total };
          }
        );

        // Số lượng đơn hàng từng tháng
        const bookingsByMonth = Array.from(
          { length: 12 },
          (_, index) => {

            const month = index + 1;

            const total = yearlyBookings.filter(item => {

              const date =
                item.created_at ||
                item.scheduled_start;

              return this.getMonth(date) === month;
            }).length;

            return { month, total };
          }
        );

        // Thống kê trạng thái đơn hàng
        const statusCounts = new Map<string, number>();

        yearlyBookings.forEach(item => {

          const status = this.normalize(
            item.booking_status ||
            item.status
          ) || 'UNKNOWN';

          statusCounts.set(
            status,
            (statusCounts.get(status) || 0) + 1
          );
        });

        const bookingStatuses = Array.from(
          statusCounts,
          ([status, total]) => ({
            status,
            total
          })
        );

        const countStatus = (...statuses: string[]) => {

          return yearlyBookings.filter(item => {

            const status = this.normalize(
              item.booking_status ||
              item.status
            );

            return statuses.includes(status);
          }).length;
        };

        return {

          success: true,
          year,

          summary: {

            totalCustomers: customers.length,

            // Caregiver Service chưa hoạt động
            totalCaregivers: 0,
            approvedCaregivers: 0,

            totalBookings: yearlyBookings.length,

            completedBookings: countStatus(
              'COMPLETED',
              'DONE',
              'FINISHED'
            ),

            pendingBookings: countStatus(
              'PENDING',
              'WAITING'
            ),

            cancelledBookings: countStatus(
              'CANCELLED',
              'CANCELED',
              'REJECTED'
            ),

            inProgressBookings: countStatus(
              'IN_PROGRESS',
              'IN PROGRESS',
              'PROCESSING'
            ),

            totalBookingValue,
            totalRevenue
          },

          revenueByMonth,
          bookingsByMonth,
          bookingStatuses,

          dataWarnings: [...warnings]
        };
      })
    );
  }

  // Tách dữ liệu từ response API
  private extractArray(response: any): any[] {

    if (Array.isArray(response)) {
      return response;
    }

    if (Array.isArray(response?.data)) {
      return response.data;
    }

    if (Array.isArray(response?.data?.data)) {
      return response.data.data;
    }

    return [];
  }

  // Chuẩn hóa trạng thái
  private normalize(value: any): string {

    return String(value ?? '')
      .trim()
      .toUpperCase();
  }

  // Chuyển tiền thành number
  private toNumber(value: any): number {

    const number = Number(value);

    return Number.isFinite(number)
      ? number
      : 0;
  }

  // Đọc năm trực tiếp từ chuỗi ngày MySQL
  private getYear(value: any): number {

    if (!value) return 0;

    if (typeof value === 'string') {

      const match = value.match(/^(\d{4})-(\d{2})-(\d{2})/);

      if (match) {
        return Number(match[1]);
      }
    }

    const date = new Date(value);

    return Number.isNaN(date.getTime())
      ? 0
      : date.getFullYear();
  }

  // Đọc tháng trực tiếp từ chuỗi ngày MySQL
  private getMonth(value: any): number {

    if (!value) return 0;

    if (typeof value === 'string') {

      const match = value.match(/^(\d{4})-(\d{2})-(\d{2})/);

      if (match) {
        return Number(match[2]);
      }
    }

    const date = new Date(value);

    return Number.isNaN(date.getTime())
      ? 0
      : date.getMonth() + 1;
  }
}
