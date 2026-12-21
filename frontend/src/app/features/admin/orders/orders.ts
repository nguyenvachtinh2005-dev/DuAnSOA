
import {
  Component,
  OnInit,
  ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import {
  OrdersService,
  CareOrder
} from './orders.service';

type OrderStatus =
  | 'Chờ xác nhận'
  | 'Đã xác nhận'
  | 'Đang thực hiện'
  | 'Hoàn thành'
  | 'Đã hủy';

@Component({
  selector: 'app-orders',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './orders.html',
  styleUrl: './orders.scss',
})
export class Orders implements OnInit {
  orders: CareOrder[] = [];

  searchKeyword = '';
  selectedStatus = 'Tất cả';
  selectedOrder: CareOrder | null = null;

  // Trạng thái đang chọn, chưa gửi API
  pendingStatus = '';

  loading = false;
  isUpdating = false;
  errorMessage = '';
  successMessage = '';

  statusOptions = [
    'Tất cả',
    'Chờ xác nhận',
    'Đã xác nhận',
    'Đang thực hiện',
    'Hoàn thành',
    'Đã hủy',
  ];

  constructor(
    private ordersService: OrdersService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    // Tự động tải dữ liệu ngay khi vào trang
    this.loadOrders();
  }

  loadOrders(): void {
    this.loading = true;
    this.errorMessage = '';
    this.cdr.detectChanges();

    this.ordersService.getBookings().subscribe({
      next: (data) => {
        this.orders = [...data];
        this.loading = false;

        console.log('[ORDERS] Loaded bookings:', data);

        // Cập nhật giao diện ngay khi nhận dữ liệu
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.loading = false;
        this.errorMessage =
          error.error?.message ||
          'Không thể tải danh sách đơn hàng.';

        console.error('[ORDERS] Load error:', error);

        this.cdr.detectChanges();
      }
    });
  }

  get filteredOrders(): CareOrder[] {
    return this.orders.filter(order => {
      const keyword = this.searchKeyword.trim().toLowerCase();

      const matchesKeyword =
        !keyword ||
        order.id.toLowerCase().includes(keyword) ||
        order.customerName.toLowerCase().includes(keyword) ||
        order.phone.includes(keyword);

      const matchesStatus =
        this.selectedStatus === 'Tất cả' ||
        order.status === this.selectedStatus;

      return matchesKeyword && matchesStatus;
    });
  }

  get totalOrders(): number {
    return this.orders.length;
  }

  countByStatus(status: OrderStatus): number {
    return this.orders.filter(
      order => order.status === status
    ).length;
  }

  formatCurrency(amount: number): string {
    return amount.toLocaleString('vi-VN') + 'đ';
  }

  openDetail(order: CareOrder): void {
    this.selectedOrder = order;
    this.pendingStatus = order.status;
    this.errorMessage = '';
    this.successMessage = '';
  }

  closeDetail(): void {
    if (this.isUpdating) {
      return;
    }

    this.selectedOrder = null;
    this.pendingStatus = '';
    this.errorMessage = '';
    this.successMessage = '';
  }

  updateStatus(): void {
    if (!this.selectedOrder || this.isUpdating) {
      return;
    }

    const order = this.selectedOrder;
    const newStatus = this.pendingStatus;

    if (
      !this.statusOptions.includes(newStatus) ||
      newStatus === 'Tất cả' ||
      newStatus === order.status
    ) {
      return;
    }

    this.errorMessage = '';
    this.successMessage = '';
    this.isUpdating = true;

    this.ordersService.updateBookingStatus(
      order.bookingId,
      newStatus
    ).subscribe({
      next: (response) => {
        order.status = newStatus;

        this.pendingStatus = newStatus;
        this.isUpdating = false;
        this.successMessage = 'Cập nhật trạng thái thành công.';

        console.log('[ORDERS] Status updated:', response);

        this.cdr.detectChanges();
      },
      error: (error) => {
        this.isUpdating = false;

        this.errorMessage =
          error.error?.message ||
          error.error?.error ||
          'Không thể cập nhật trạng thái đơn hàng.';

        console.error('[ORDERS] Update status error:', error);
        console.error('[ORDERS] API error response:', error.error);

        this.cdr.detectChanges();
      }
    });
  }

  getStatusClass(status: string): string {
    switch (status) {
      case 'Chờ xác nhận':
        return 'pending';

      case 'Đã xác nhận':
        return 'confirmed';

      case 'Đang thực hiện':
        return 'processing';

      case 'Hoàn thành':
        return 'completed';

      case 'Đã hủy':
        return 'cancelled';

      default:
        return '';
    }
  }
}
