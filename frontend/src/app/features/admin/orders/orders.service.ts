
import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, forkJoin, of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';

export interface BookingApi {
  id: number;
  customer_id: number;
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

interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
}

@Injectable({
  providedIn: 'root'
})
export class OrdersService {
  private readonly bookingApi =
    'http://localhost:3006/api/bookings';

  private readonly accountApi =
    'http://localhost:3002/api/accounts';

  constructor(private http: HttpClient) {}

  private getAuthOptions() {
    const token = localStorage.getItem('token');

    return {
      headers: new HttpHeaders(
        token ? { Authorization: `Bearer ${token}` } : {}
      )
    };
  }

  getBookings(): Observable<CareOrder[]> {
    return this.http.get<ApiResponse<BookingApi[]>>(
      this.bookingApi,
      this.getAuthOptions()
    ).pipe(
      switchMap(response => {
        const bookings = response.data || [];

        if (!bookings.length) {
          return of([]);
        }

        const customerIds = [
          ...new Set(bookings.map(item => item.customer_id))
        ];

        const customerRequests = customerIds.map(customerId =>
          this.getCustomerName(customerId).pipe(
            map(name => ({ customerId, name }))
          )
        );

        return forkJoin(customerRequests).pipe(
          map(customers => {
            const customerMap = new Map<number, string>();

            customers.forEach(customer => {
              customerMap.set(customer.customerId, customer.name);
            });

            return bookings.map(booking =>
              this.mapBooking(
                booking,
                customerMap.get(booking.customer_id)
              )
            );
          })
        );
      })
    );
  }

  private getCustomerName(customerId: number): Observable<string> {
    return this.http.get<
      ApiResponse<{ user_id: number; full_name: string | null }>
    >(
      `${this.accountApi}/users/${customerId}/name`,
      this.getAuthOptions()
    ).pipe(
      map(response =>
        response.data?.full_name || `Khách hàng #${customerId}`
      ),
      catchError(error => {
        console.error(
          `[ORDERS] Không lấy được tên khách hàng ${customerId}:`,
          error
        );

        return of(`Khách hàng #${customerId}`);
      })
    );
  }

  // Chuẩn hóa ngày thành yyyy-MM-dd để Angular DatePipe đọc được
  private normalizeDate(value: string | null | undefined): string {
    if (!value) {
      return '';
    }

    const trimmed = value.trim();

    // Trường hợp API trả về dd/MM/yyyy
    const vietnamDate = trimmed.match(
      /^(\d{2})\/(\d{2})\/(\d{4})$/
    );

    if (vietnamDate) {
      return `${vietnamDate[3]}-${vietnamDate[2]}-${vietnamDate[1]}`;
    }

    // Trường hợp API trả về ISO hoặc chuỗi ngày hợp lệ
    const date = new Date(trimmed);

    if (Number.isNaN(date.getTime())) {
      return '';
    }

    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');

    return `${year}-${month}-${day}`;
  }

  private mapBooking(
    booking: BookingApi,
    customerName?: string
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
      bookingId: booking.id,

      customerName:
        customerName || `Khách hàng #${booking.customer_id}`,

      phone: 'Chưa có thông tin',

      serviceName:
        booking.care_service_name || 'Chưa xác định',

      caregiverName: 'Chưa phân công',

      bookingDate: this.normalizeDate(booking.created_at),

      startDate: this.normalizeDate(booking.scheduled_start),

      startTime: Number.isNaN(start.getTime())
        ? ''
        : start.toLocaleTimeString('vi-VN', {
            hour: '2-digit',
            minute: '2-digit'
          }),

      duration: Number(booking.duration_hours) || 0,

      address: address || 'Chưa có địa chỉ',

      totalAmount: Number(booking.total_amount) || 0,

      status: this.mapStatus(booking.booking_status),

      note:
        booking.customer_note ||
        booking.cancellation_reason ||
        ''
    };
  }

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

  updateBookingStatus(
    bookingId: number,
    status: string
  ): Observable<any> {
    const statusMap: Record<string, string> = {
      'Đã xác nhận': 'CONFIRMED',
      'Đang thực hiện': 'IN_PROGRESS',
      'Hoàn thành': 'COMPLETED',
      'Đã hủy': 'CANCELLED'
    };

    const apiStatus = statusMap[status];

    if (!apiStatus) {
      throw new Error('Trạng thái đơn hàng không hợp lệ.');
    }

    return this.http.patch(
      `${this.bookingApi}/${bookingId}/status`,
      {
        booking_status: apiStatus,
        note: 'Cập nhật trạng thái từ trang quản trị'
      },
      this.getAuthOptions()
    );
  }
}
