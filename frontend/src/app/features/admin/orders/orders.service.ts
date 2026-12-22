import { Injectable } from '@angular/core';
import {
  HttpClient,
  HttpHeaders,
  HttpParams
} from '@angular/common/http';

import { Observable, forkJoin, of } from 'rxjs';
import { map, switchMap, catchError } from 'rxjs/operators';

export interface BookingApi {
  id: number;
  customer_id: number;

  customer_name?: string | null;
  customer_full_name?: string | null;
  customer_phone?: string | null;

  caregiver_id?: number | null;
  caregiver_name?: string | null;
  caregiver_full_name?: string | null;

  recipient_id: number;
  care_service_id: number;
  scheduled_start: string;
  scheduled_end: string;
  duration_hours: number;
  total_amount: number;
  booking_status: string;
  customer_note: string | null;
  cancellation_reason: string | null;
  created_at: string;
  recipient_name: string | null;
  detail_address: string | null;
  ward: string | null;
  district: string | null;
  province: string | null;
  care_service_name: string | null;
}

export interface CustomerProfile {
  user_id: number;
  full_name: string | null;
  phone?: string | null;
}

export interface CareOrder {
  id: string;
  bookingId: number;
  customerName: string;
  phone: string;
  serviceName: string;
  caregiverName: string;
  bookingDate: string;
  startDate: string;
  startTime: string;
  duration: number;
  address: string;
  totalAmount: number;
  status: string;
  note: string;
}

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
}

@Injectable({
  providedIn: 'root'
})
export class OrdersService {

  private readonly bookingApi =
    'http://localhost:3000/api/bookings';

  private readonly accountApi =
    'http://localhost:3000/api/accounts';

  constructor(private http: HttpClient) {}

  // =========================
  // TOKEN ADMIN
  // =========================

  private getAuthOptions() {

    const token = localStorage.getItem('token');

    return {
      headers: new HttpHeaders(
        token
          ? { Authorization: `Bearer ${token}` }
          : {}
      )
    };
  }

  // =========================
  // LẤY DANH SÁCH ĐƠN HÀNG
  // =========================

  getBookings(): Observable<CareOrder[]> {

    return this.http.get<ApiResponse<BookingApi[]>>(
      this.bookingApi,
      this.getAuthOptions()
    ).pipe(

      switchMap(response => {

        if (response.success === false) {
          throw new Error(
            response.message ||
            'Không thể tải danh sách đơn hàng.'
          );
        }

        const bookings = response.data || [];

        if (!bookings.length) {
          return of([]);
        }

        // Lấy các ID khách hàng không trùng nhau
        const customerIds = [
          ...new Set(
            bookings.map(item => Number(item.customer_id))
          )
        ];

        // Gọi Account Service lấy thông tin khách hàng
        const requests = customerIds.map(customerId =>

          this.getCustomerProfile(customerId).pipe(

            map(profile => ({
              customerId,
              profile
            }))

          )
        );

        return forkJoin(requests).pipe(

          map(customers => {

            const customerMap =
              new Map<number, CustomerProfile | null>();

            customers.forEach(customer => {

              customerMap.set(
                customer.customerId,
                customer.profile
              );

            });

            return bookings.map(booking =>

              this.mapBooking(
                booking,
                customerMap.get(Number(booking.customer_id))
              )

            );
          })
        );
      })
    );
  }

  // =========================
  // LẤY THÔNG TIN KHÁCH HÀNG
  // =========================

  private getCustomerProfile(
    customerId: number
  ): Observable<CustomerProfile | null> {

    return this.http.get<ApiResponse<CustomerProfile>>(
      `${this.accountApi}/profile`,
      {
        ...this.getAuthOptions(),

        params: new HttpParams()
          .set('userId', String(customerId))
      }
    ).pipe(

      map(response => {

        if (
          !response.success ||
          Number(response.data?.user_id) !== customerId
        ) {
          return null;
        }

        return response.data;
      }),

      // Nếu không lấy được hồ sơ thì lấy riêng họ tên
      catchError(() =>

        this.http.get<ApiResponse<CustomerProfile>>(
          `${this.accountApi}/users/${customerId}/name`,
          this.getAuthOptions()
        ).pipe(

          map(response =>
            response.success ? response.data : null
          ),

          catchError(() => of(null))
        )
      )
    );
  }

  // =========================
  // CHUẨN HÓA NGÀY
  // =========================

  private normalizeDate(
    value: string | null | undefined
  ): string {

    if (!value) {
      return '';
    }

    const trimmed = value.trim();

    const vietnamDate = trimmed.match(
      /^(\d{2})\/(\d{2})\/(\d{4})$/
    );

    if (vietnamDate) {
      return `${vietnamDate[3]}-${vietnamDate[2]}-${vietnamDate[1]}`;
    }

    const date = new Date(trimmed);

    if (Number.isNaN(date.getTime())) {
      return '';
    }

    const year = date.getFullYear();

    const month = String(
      date.getMonth() + 1
    ).padStart(2, '0');

    const day = String(
      date.getDate()
    ).padStart(2, '0');

    return `${year}-${month}-${day}`;
  }

  // =========================
  // CHUYỂN DỮ LIỆU API
  // =========================

  private mapBooking(
    booking: BookingApi,
    customer?: CustomerProfile | null
  ): CareOrder {

    const start = new Date(booking.scheduled_start);

    const address = [
      booking.detail_address,
      booking.ward,
      booking.district,
      booking.province
    ].filter(Boolean).join(', ');

    return {

      id: `DH${String(booking.id).padStart(3, '0')}`,

      bookingId: Number(booking.id),

      // Họ tên khách hàng từ Account Service
      customerName:
        customer?.full_name ||
        booking.customer_name ||
        booking.customer_full_name ||
        `Khách hàng #${booking.customer_id}`,

      // Số điện thoại khách hàng
      phone:
        customer?.phone ||
        booking.customer_phone ||
        'Chưa có thông tin',

      serviceName:
        booking.care_service_name ||
        'Chưa xác định',

      caregiverName:
        booking.caregiver_name ||
        booking.caregiver_full_name ||
        (
          booking.caregiver_id
            ? `Người chăm sóc #${booking.caregiver_id}`
            : booking.caregiver_id === null
              ? 'Chưa phân công'
              : 'Chưa có thông tin'
        ),

      bookingDate:
        this.normalizeDate(booking.created_at),

      startDate:
        this.normalizeDate(booking.scheduled_start),

      startTime: Number.isNaN(start.getTime())
        ? ''
        : start.toLocaleTimeString('vi-VN', {
            hour: '2-digit',
            minute: '2-digit'
          }),

      duration:
        Number(booking.duration_hours) || 0,

      address:
        address || 'Chưa có địa chỉ',

      totalAmount:
        Number(booking.total_amount) || 0,

      status:
        this.mapStatus(booking.booking_status),

      note:
        booking.customer_note ||
        booking.cancellation_reason ||
        ''
    };
  }

  // =========================
  // TRẠNG THÁI ĐƠN HÀNG
  // =========================

  private mapStatus(status: string): string {

    const statusMap: Record<string, string> = {

      PENDING: 'Chờ xác nhận',

      CONFIRMED: 'Đã xác nhận',

      IN_PROGRESS: 'Đang thực hiện',

      COMPLETED: 'Hoàn thành',

      CANCELLED: 'Đã hủy'
    };

    return statusMap[status] || status;
  }

  // =========================
  // CẬP NHẬT TRẠNG THÁI
  // =========================

  updateBookingStatus(
    bookingId: number,
    status: string
  ): Observable<ApiResponse<unknown>> {

    const statusMap: Record<string, string> = {

      'Đã xác nhận': 'CONFIRMED',

      'Đang thực hiện': 'IN_PROGRESS',

      'Hoàn thành': 'COMPLETED',

      'Đã hủy': 'CANCELLED'
    };

    const apiStatus = statusMap[status];

    if (!apiStatus) {

      throw new Error(
        'Trạng thái đơn hàng không hợp lệ.'
      );
    }

    return this.http.patch<ApiResponse<unknown>>(
      `${this.bookingApi}/${bookingId}/status`,
      {
        booking_status: apiStatus,
        note: 'Cập nhật trạng thái từ trang quản trị'
      },
      this.getAuthOptions()
    );
  }
}