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
import { Observable } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import {
  ServiceManagementService,
  CareService,
  CareCategory,
  ApiResponse
} from './service-management.service';

interface ToastMessage {
  type: 'success' | 'error';
  message: string;
}

interface ConfirmAction {
  title: string;
  message: string;
  buttonText: string;
  danger: boolean;
  run: () => void;
}

@Component({
  selector: 'app-service-management',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './service-management.html',
  styleUrl: './service-management.scss'
})
export class ServiceManagement implements OnInit, OnDestroy {

  services: CareService[] = [];
  categories: CareCategory[] = [];

  loading = false;
  saving = false;

  searchText = '';
  selectedCategoryId: number | null = null;

  showModal = false;
  showDetail = false;
  isEditing = false;

  selectedService: CareService | null = null;

  // Thông báo
  toasts: ToastMessage[] = [];

  private toastTimer: ReturnType<typeof setTimeout> | null = null;

  // Modal xác nhận
  confirmation: ConfirmAction | null = null;

  // Form thêm và sửa dịch vụ
  form = {
    category_id: null as number | null,
    name: '',
    description: '',
    price_per_hour: 0
  };

  constructor(
    private serviceApi: ServiceManagementService,
    private cdr: ChangeDetectorRef,
    private destroyRef: DestroyRef
  ) {}

  ngOnInit(): void {
    this.loadData();
  }

  ngOnDestroy(): void {
    if (this.toastTimer !== null) {
      clearTimeout(this.toastTimer);
    }
  }

  // =========================
  // THÔNG BÁO TOAST
  // =========================

  showToast(
    type: 'success' | 'error',
    message: string
  ): void {

    this.clearMessages();

    this.toasts = [
      {
        type: type,
        message: message
      }
    ];

    this.cdr.markForCheck();

    // Tự đóng sau 3 giây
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
  // LOAD DATA
  // =========================

  loadData(): void {
    this.loadCategories();
    this.loadServices();
  }

  loadCategories(): void {

    this.serviceApi.getCategories()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({

        next: response => {

          if (response.success) {

            this.categories = (response.data || []).map(
              category => ({
                ...category,
                id: Number(category.id)
              })
            );

          } else {

            this.showToast(
              'error',
              response.message ||
              'Không thể tải danh mục dịch vụ.'
            );
          }

          this.cdr.markForCheck();
        },

        error: error => {

          this.showToast(
            'error',
            error.error?.message ||
            'Không thể tải danh mục dịch vụ.'
          );

          this.cdr.markForCheck();
        }
      });
  }

  loadServices(): void {

    this.loading = true;

    this.cdr.markForCheck();

    this.serviceApi.getServices()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({

        next: response => {

          this.loading = false;

          if (response.success) {

            this.services = (response.data || []).map(
              service => ({
                ...service,
                id: Number(service.id),
                category_id: Number(service.category_id),
                price_per_hour: Number(service.price_per_hour)
              })
            );

          } else {

            this.showToast(
              'error',
              response.message ||
              'Không thể tải danh sách dịch vụ.'
            );
          }

          this.cdr.markForCheck();
        },

        error: error => {

          this.loading = false;

          this.showToast(
            'error',
            error.error?.message ||
            'Không thể kết nối đến Care Service.'
          );

          this.cdr.markForCheck();
        }
      });
  }

  // =========================
  // FILTER
  // =========================

  get filteredServices(): CareService[] {

    const keyword = this.searchText
      .trim()
      .toLowerCase();

    return this.services.filter(service => {

      const matchesKeyword =
        !keyword ||
        service.name?.toLowerCase().includes(keyword) ||
        service.category_name?.toLowerCase().includes(keyword);

      const matchesCategory =
        this.selectedCategoryId === null ||
        Number(service.category_id) ===
        Number(this.selectedCategoryId);

      return matchesKeyword && matchesCategory;
    });
  }

  get activeCount(): number {

    return this.services.filter(
      item => item.service_status === 'ACTIVE'
    ).length;
  }

  get inactiveCount(): number {

    return this.services.filter(
      item => item.service_status === 'INACTIVE'
    ).length;
  }

  trackByService(index: number, service: CareService): number {
    return service.id;
  }

  // =========================
  // ADD SERVICE
  // =========================

  openAddForm(): void {

    if (this.saving) {
      return;
    }

    this.isEditing = false;
    this.selectedService = null;
    this.showDetail = false;

    this.resetForm();

    this.showModal = true;

    this.cdr.markForCheck();
  }

  // =========================
  // VIEW DETAIL
  // =========================

  openDetail(service: CareService): void {

    if (this.saving) {
      return;
    }

    this.selectedService = service;
    this.showDetail = true;
    this.showModal = true;
    this.isEditing = false;

    this.form = {
      category_id: Number(service.category_id),
      name: service.name,
      description: service.description || '',
      price_per_hour: Number(service.price_per_hour)
    };

    this.cdr.markForCheck();
  }

  // =========================
  // EDIT SERVICE
  // =========================

  openEditForm(): void {

    if (!this.selectedService || this.saving) {
      return;
    }

    this.isEditing = true;
    this.showDetail = false;

    this.form = {
      category_id: Number(this.selectedService.category_id),
      name: this.selectedService.name,
      description: this.selectedService.description || '',
      price_per_hour: Number(
        this.selectedService.price_per_hour
      )
    };

    this.cdr.markForCheck();
  }

  backToDetail(): void {

    if (this.saving) {
      return;
    }

    if (this.selectedService) {

      this.showDetail = true;
      this.isEditing = false;

    } else {

      this.closeModal();
    }

    this.cdr.markForCheck();
  }

  // =========================
  // XỬ LÝ REQUEST
  // =========================

  private executeRequest(
    request: Observable<ApiResponse<unknown>>,
    successText: string,
    errorText: string
  ): void {

    if (this.saving) {
      return;
    }

    this.saving = true;

    this.clearMessages();

    this.cdr.markForCheck();

    request
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({

        next: response => {

          this.saving = false;

          if (!response.success) {

            this.showToast(
              'error',
              response.message || errorText
            );

            this.cdr.markForCheck();

            return;
          }

          // Đóng modal
          this.closeModal();

          // Hiển thị thông báo
          this.showToast('success', successText);

          // Cập nhật danh sách và thống kê
          this.loadServices();

          this.cdr.markForCheck();
        },

        error: error => {

          this.saving = false;

          this.showToast(
            'error',
            error.error?.message || errorText
          );

          this.cdr.markForCheck();
        }
      });
  }

  // =========================
  // SAVE SERVICE
  // =========================

  saveService(): void {

    if (this.saving) {
      return;
    }

    const name = this.form.name.trim();
    const categoryId = Number(this.form.category_id);
    const price = Number(this.form.price_per_hour);

    if (!name) {

      this.showToast(
        'error',
        'Vui lòng nhập tên dịch vụ.'
      );

      return;
    }

    if (!Number.isInteger(categoryId) || categoryId <= 0) {

      this.showToast(
        'error',
        'Vui lòng chọn danh mục dịch vụ.'
      );

      return;
    }

    if (
      this.form.price_per_hour === null ||
      !Number.isFinite(price) ||
      price < 0
    ) {

      this.showToast(
        'error',
        'Giá dịch vụ không hợp lệ.'
      );

      return;
    }

    const payload = {
      category_id: categoryId,
      name: name,
      description: this.form.description.trim(),
      price_per_hour: price
    };

    // Chỉnh sửa dịch vụ
    if (this.isEditing && this.selectedService) {

      this.executeRequest(

        this.serviceApi.updateService(
          Number(this.selectedService.id),
          payload
        ),

        'Cập nhật dịch vụ thành công.',
        'Cập nhật dịch vụ thất bại.'
      );

    } else {

      // Thêm dịch vụ
      this.executeRequest(

        this.serviceApi.createService(payload),

        'Thêm dịch vụ thành công.',
        'Thêm dịch vụ thất bại.'
      );
    }
  }

  // =========================
  // CHANGE STATUS
  // =========================

  toggleStatus(service: CareService): void {

    if (this.saving) {
      return;
    }

    const newStatus =
      service.service_status === 'ACTIVE'
        ? 'INACTIVE'
        : 'ACTIVE';

    const actionText =
      newStatus === 'ACTIVE'
        ? 'kích hoạt lại'
        : 'ngừng hoạt động';

    this.confirmation = {

      title: newStatus === 'ACTIVE'
        ? 'Xác nhận kích hoạt dịch vụ'
        : 'Xác nhận ngừng hoạt động',

      message:
        `Bạn có chắc chắn muốn ${actionText} dịch vụ "${service.name}" không?`,

      buttonText: newStatus === 'ACTIVE'
        ? 'Kích hoạt'
        : 'Ngừng hoạt động',

      danger: false,

      run: () => {

        this.executeRequest(

          this.serviceApi.updateServiceStatus(
            Number(service.id),
            newStatus
          ),

          newStatus === 'ACTIVE'
            ? 'Kích hoạt dịch vụ thành công.'
            : 'Ngừng hoạt động dịch vụ thành công.',

          'Không thể cập nhật trạng thái dịch vụ.'
        );
      }
    };

    this.cdr.markForCheck();
  }

  // =========================
  // DELETE SERVICE
  // =========================

  deleteService(service: CareService): void {

    if (this.saving) {
      return;
    }

    this.confirmation = {

      title: 'Xác nhận xóa dịch vụ',

      message:
        `Bạn có chắc chắn muốn xóa dịch vụ "${service.name}" không? Thao tác này không thể hoàn tác.`,

      buttonText: 'Xóa dịch vụ',

      danger: true,

      run: () => {

        this.executeRequest(

          this.serviceApi.deleteService(
            Number(service.id)
          ),

          'Xóa dịch vụ thành công.',
          'Xóa dịch vụ thất bại.'
        );
      }
    };

    this.cdr.markForCheck();
  }

  // =========================
  // MODAL XÁC NHẬN
  // =========================

  confirmOperation(): void {

    if (!this.confirmation || this.saving) {
      return;
    }

    const operation = this.confirmation.run;

    this.confirmation = null;

    this.cdr.markForCheck();

    operation();
  }

  cancelConfirmation(): void {

    this.confirmation = null;

    this.cdr.markForCheck();
  }

  // Đóng modal bằng phím Escape
  @HostListener('document:keydown.escape')
  handleEscape(): void {

    if (this.confirmation) {

      this.cancelConfirmation();

    } else if (this.showModal && !this.saving) {

      this.closeModal();
    }
  }

  // =========================
  // CLOSE MODAL
  // =========================

  closeModal(): void {

    if (this.saving) {
      return;
    }

    this.showModal = false;
    this.showDetail = false;
    this.isEditing = false;

    this.selectedService = null;
    this.confirmation = null;

    this.resetForm();

    this.cdr.markForCheck();
  }

  resetForm(): void {

    this.form = {
      category_id: null,
      name: '',
      description: '',
      price_per_hour: 0
    };
  }
  // =========================
// PHÂN TRANG
// =========================

currentPage = 1;
pageSize = 5;

pageSizeOptions = [5, 10, 20];

get totalPages(): number {
  return Math.max(
    1,
    Math.ceil(this.filteredServices.length / this.pageSize)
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

get paginatedServices(): CareService[] {
  const start = (this.pageNumber - 1) * this.pageSize;

  return this.filteredServices.slice(
    start,
    start + this.pageSize
  );
}

get firstItem(): number {
  return this.filteredServices.length === 0
    ? 0
    : (this.pageNumber - 1) * this.pageSize + 1;
}

get lastItem(): number {
  return Math.min(
    this.pageNumber * this.pageSize,
    this.filteredServices.length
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