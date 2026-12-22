import {
  Component,
  OnInit,
  OnDestroy,
  ChangeDetectorRef,
  DestroyRef,
  HostListener
} from '@angular/core';

import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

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

interface ToastMessage {
  type: 'success' | 'error';
  message: string;
}

@Component({
  selector: 'app-orders',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './orders.html',
  styleUrl: './orders.scss'
})
export class Orders implements OnInit, OnDestroy {

  orders: CareOrder[] = [];

  searchKeyword = '';
  selectedStatus = 'Tất cả';

  selectedOrder: CareOrder | null = null;

  pendingStatus = '';

  loading = false;
  loadFailed = false;
  isUpdating = false;

  showConfirmation = false;

  toasts: ToastMessage[] = [];

  private toastTimer: ReturnType<typeof setTimeout> | null = null;

  statusOptions = [
    'Tất cả',
    'Chờ xác nhận',
    'Đã xác nhận',
    'Đang thực hiện',
    'Hoàn thành',
    'Đã hủy'
  ];

  constructor(
    private ordersService: OrdersService,
    private cdr: ChangeDetectorRef,
    private destroyRef: DestroyRef
  ) {}

  ngOnInit(): void {
    this.loadOrders();
  }

  ngOnDestroy(): void {

    if (this.toastTimer !== null) {
      clearTimeout(this.toastTimer);
    }
  }

  // =========================
  // TOAST 3 GIÂY
  // =========================

  showToast(
    type: 'success' | 'error',
    message: string
  ): void {

    this.clearMessages();

    this.toasts = [{ type, message }];

    this.cdr.markForCheck();

    this.toastTimer = setTimeout(() => {

      this.clearMessages();

    }, 3000);
  }

  clearMessages(): void {

    if (this.toastTimer !== null) {

      clearTimeout(this.toastTimer);

      this.toastTimer = null;
    }

    this.toasts = [];

    this.cdr.markForCheck();
  }

  // =========================
  // TẢI ĐƠN HÀNG
  // =========================

  loadOrders(): void {

    if (this.loading) {
      return;
    }

    this.loading = true;
    this.loadFailed = false;

    this.cdr.markForCheck();

    this.ordersService.getBookings()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({

        next: data => {

          this.orders = [...data];

          this.loading = false;

          this.cdr.markForCheck();
        },

        error: error => {

          this.loading = false;
          this.loadFailed = true;

          this.showToast(
            'error',
            error.error?.message ||
            'Không thể tải danh sách đơn hàng.'
          );

          this.cdr.markForCheck();
        }
      });
  }

  // =========================
  // TÌM KIẾM VÀ LỌC
  // =========================

  get filteredOrders(): CareOrder[] {

    const keyword = this.searchKeyword
      .trim()
      .toLowerCase();

    return this.orders.filter(order => {

      const matchesKeyword =
        !keyword ||
        order.id.toLowerCase().includes(keyword) ||
        order.customerName.toLowerCase().includes(keyword) ||
        order.phone.includes(keyword) ||
        order.serviceName.toLowerCase().includes(keyword);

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

  trackByOrder(
    index: number,
    order: CareOrder
  ): number {

    return order.bookingId;
  }

  formatCurrency(amount: number): string {

    return amount.toLocaleString('vi-VN') + 'đ';
  }

  // =========================
  // CHI TIẾT ĐƠN HÀNG
  // =========================

  openDetail(order: CareOrder): void {

    if (this.isUpdating) {
      return;
    }

    this.selectedOrder = order;
    this.pendingStatus = order.status;

    this.cdr.markForCheck();
  }

  closeDetail(): void {

    if (this.isUpdating) {
      return;
    }

    this.selectedOrder = null;
    this.pendingStatus = '';
    this.showConfirmation = false;

    this.cdr.markForCheck();
  }

  // Danh sách trạng thái được phép chuyển đổi
get allowedNextStatuses(): string[] {

  if (!this.selectedOrder) {
    return [];
  }

  const transitions: Record<string, string[]> = {

    'Chờ xác nhận': [
      'Đã xác nhận',
      'Đã hủy'
    ],

    'Đã xác nhận': [
      'Đang thực hiện'
    ],

    'Đang thực hiện': [
      'Hoàn thành'
    ],

    'Hoàn thành': [],

    'Đã hủy': []
  };

  return transitions[this.selectedOrder.status] || [];
}

// Danh sách hiển thị trong select
get updateStatusOptions(): string[] {

  if (!this.selectedOrder) {
    return [];
  }

  return [
    this.selectedOrder.status,
    ...this.allowedNextStatuses
  ];
}

// Kiểm tra có được phép cập nhật không
get canUpdateStatus(): boolean {

  return (
    this.selectedOrder !== null &&
    !this.isUpdating &&
    this.allowedNextStatuses.includes(this.pendingStatus)
  );
}

  // =========================
  // MỞ MODAL XÁC NHẬN
  // =========================

  updateStatus(): void {

    if (!this.canUpdateStatus) {
      return;
    }

    this.showConfirmation = true;

    this.cdr.markForCheck();
  }

  cancelConfirmation(): void {

    this.showConfirmation = false;

    this.cdr.markForCheck();
  }

  // =========================
  // XÁC NHẬN CẬP NHẬT
  // =========================

  confirmUpdateStatus(): void {

    if (
      !this.selectedOrder ||
      !this.canUpdateStatus
    ) {
      return;
    }

    const order = this.selectedOrder;
    const newStatus = this.pendingStatus;

    this.showConfirmation = false;

    this.isUpdating = true;

    this.clearMessages();

    this.cdr.markForCheck();

    this.ordersService.updateBookingStatus(
      order.bookingId,
      newStatus
    )
    .pipe(takeUntilDestroyed(this.destroyRef))
    .subscribe({

      next: response => {

        this.isUpdating = false;

        if (response.success === false) {

          this.showToast(
            'error',
            response.message ||
            'Không thể cập nhật trạng thái đơn hàng.'
          );

          this.cdr.markForCheck();

          return;
        }

        // Cập nhật danh sách ngay sau khi API thành công
        this.orders = this.orders.map(item =>

          item.bookingId === order.bookingId
            ? {
                ...item,
                status: newStatus
              }
            : item

        );

        this.closeDetail();

        this.showToast(
          'success',
          'Cập nhật trạng thái đơn hàng thành công.'
        );

        // Đồng bộ lại dữ liệu với Backend
        this.loadOrders();

        this.cdr.markForCheck();
      },

      error: error => {

        this.isUpdating = false;

        this.showToast(
          'error',
          error.error?.message ||
          error.error?.error ||
          'Không thể cập nhật trạng thái đơn hàng.'
        );

        this.cdr.markForCheck();
      }
    });
  }

  // =========================
  // ĐÓNG MODAL BẰNG ESC
  // =========================

  @HostListener('document:keydown.escape')
  handleEscape(): void {

    if (this.showConfirmation) {

      this.cancelConfirmation();

    } else if (
      this.selectedOrder &&
      !this.isUpdating
    ) {

      this.closeDetail();
    }
  }

  // =========================
  // CLASS TRẠNG THÁI
  // =========================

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
  // Phân trang
  // =========================
// PHÂN TRANG
// =========================

currentPage = 1;
pageSize = 5;

pageSizeOptions = [5, 10, 20];

get totalPages(): number {
  return Math.max(
    1,
    Math.ceil(this.filteredOrders.length / this.pageSize)
  );
}

get pageNumber(): number {
  return Math.max(
    1,
    Math.min(this.currentPage, this.totalPages)
  );
}

get pages(): number[] {
  return Array.from(
    { length: this.totalPages },
    (_, index) => index + 1
  );
}

get paginatedOrders(): CareOrder[] {
  const start = (this.pageNumber - 1) * this.pageSize;

  return this.filteredOrders.slice(
    start,
    start + this.pageSize
  );
}

get firstItem(): number {
  return this.filteredOrders.length === 0
    ? 0
    : (this.pageNumber - 1) * this.pageSize + 1;
}

get lastItem(): number {
  return Math.min(
    this.pageNumber * this.pageSize,
    this.filteredOrders.length
  );
}

goToPage(page: number): void {
  if (page >= 1 && page <= this.totalPages) {
    this.currentPage = page;
  }
}

previousPage(): void {
  this.goToPage(this.pageNumber - 1);
}

nextPage(): void {
  this.goToPage(this.pageNumber + 1);
}

resetPage(): void {
  this.currentPage = 1;
}

changePageSize(size: number): void {
  this.pageSize = Number(size);
  this.currentPage = 1;
}
}