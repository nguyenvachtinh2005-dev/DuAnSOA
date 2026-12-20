
import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import {
  ServiceManagementService,
  CareService,
  CareCategory
} from './service-management.service';

@Component({
  selector: 'app-service-management',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './service-management.html',
  styleUrl: './service-management.scss'
})
export class ServiceManagement implements OnInit {

  services: CareService[] = [];
  categories: CareCategory[] = [];

  loading = false;
  saving = false;

  errorMessage = '';
  successMessage = '';

  searchText = '';
  selectedCategoryId: number | null = null;

  showModal = false;
  showDetail = false;
  isEditing = false;

  selectedService: CareService | null = null;

  form = {
    category_id: null as number | null,
    name: '',
    description: '',
    price_per_hour: 0
  };

  constructor(
    private serviceApi: ServiceManagementService
  ) {}

  ngOnInit(): void {
    this.loadData();
  }

  // =========================
  // LOAD DATA
  // =========================

  loadData(): void {
    this.loadCategories();
    this.loadServices();
  }

  loadCategories(): void {
    this.serviceApi.getCategories().subscribe({
      next: response => {
        this.categories = response.success
          ? response.data || []
          : [];

        console.log('[CATEGORIES]', this.categories);
      },
      error: error => {
        console.error('[LOAD CATEGORIES ERROR]', error);
      }
    });
  }

  loadServices(): void {
    this.loading = true;
    this.errorMessage = '';

    this.serviceApi.getServices().subscribe({
      next: response => {
        if (response.success) {
          this.services = (response.data || []).map(service => ({
            ...service,
            id: Number(service.id),
            category_id: Number(service.category_id),
            price_per_hour: Number(service.price_per_hour)
          }));
        } else {
          this.errorMessage =
            response.message || 'Không thể tải danh sách dịch vụ.';
        }

        console.log('[SERVICES]', this.services);

        this.loading = false;
      },
      error: error => {
        console.error('[LOAD SERVICES ERROR]', error);

        this.errorMessage =
          error.error?.message ||
          'Không thể kết nối đến Care Service.';

        this.loading = false;
      }
    });
  }

  // =========================
  // FILTER
  // =========================

  get filteredServices(): CareService[] {
    const keyword = this.searchText.trim().toLowerCase();

    return this.services.filter(service => {
      const matchesKeyword =
        !keyword ||
        service.name?.toLowerCase().includes(keyword) ||
        service.category_name?.toLowerCase().includes(keyword);

      const matchesCategory =
        this.selectedCategoryId === null ||
        Number(service.category_id) === Number(this.selectedCategoryId);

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

  // =========================
  // ADD SERVICE
  // =========================

  openAddForm(): void {
    this.isEditing = false;
    this.selectedService = null;
    this.showDetail = false;

    this.resetForm();
    this.clearMessages();

    this.showModal = true;
  }

  // =========================
  // VIEW SERVICE DETAIL
  // =========================

  openDetail(service: CareService): void {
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

    this.clearMessages();
  }

  // =========================
  // EDIT SERVICE
  // =========================

  openEditForm(): void {
    if (!this.selectedService) {
      return;
    }

    this.isEditing = true;
    this.showDetail = false;

    this.form = {
      category_id: Number(this.selectedService.category_id),
      name: this.selectedService.name,
      description: this.selectedService.description || '',
      price_per_hour: Number(this.selectedService.price_per_hour)
    };

    this.clearMessages();
  }

  // =========================
  // SAVE SERVICE
  // =========================

  saveService(): void {
    const name = this.form.name.trim();
    const price = Number(this.form.price_per_hour);
    const categoryId = Number(this.form.category_id);

    if (!name) {
      this.errorMessage = 'Vui lòng nhập tên dịch vụ.';
      return;
    }

    if (!Number.isInteger(categoryId) || categoryId <= 0) {
      this.errorMessage = 'Vui lòng chọn danh mục.';
      return;
    }

    if (!Number.isFinite(price) || price < 0) {
      this.errorMessage = 'Giá dịch vụ không hợp lệ.';
      return;
    }

    const payload = {
      category_id: categoryId,
      name: name,
      description: this.form.description.trim(),
      price_per_hour: price
    };

    this.saving = true;
    this.clearMessages();

    const isUpdate = this.isEditing && this.selectedService !== null;

    console.log(
      '[SAVE] Mode:',
      isUpdate ? 'UPDATE' : 'CREATE'
    );

    console.log(
      '[SAVE] Updating service ID:',
      this.selectedService?.id
    );

    console.log('[SAVE] Payload:', payload);

    const request = isUpdate
      ? this.serviceApi.updateService(
          Number(this.selectedService!.id),
          payload
        )
      : this.serviceApi.createService(payload);

    request.subscribe({
      next: response => {
        this.saving = false;

        console.log('[SAVE SUCCESS]', response);

        if (!response.success) {
          this.errorMessage =
            response.message || 'Không thể lưu dịch vụ.';
          return;
        }

        this.successMessage = isUpdate
          ? 'Cập nhật dịch vụ thành công.'
          : 'Thêm dịch vụ thành công.';

        this.closeModal();
        this.loadServices();
      },

      error: error => {
        this.saving = false;

        console.error('[SAVE ERROR] Response:', error.error);
        console.error('[SAVE ERROR] Status:', error.status);
        console.error('[SAVE ERROR] URL:', error.url);

        this.errorMessage =
          error.error?.message ||
          'Lưu dịch vụ thất bại.';
      }
    });
  }

  // =========================
  // CHANGE STATUS
  // =========================

  toggleStatus(service: CareService): void {
    const newStatus =
      service.service_status === 'ACTIVE'
        ? 'INACTIVE'
        : 'ACTIVE';

    const actionText =
      newStatus === 'ACTIVE'
        ? 'kích hoạt lại'
        : 'ngừng hoạt động';

    if (!confirm(
      `Bạn có chắc muốn ${actionText} dịch vụ "${service.name}"?`
    )) {
      return;
    }

    this.serviceApi.updateServiceStatus(
      Number(service.id),
      newStatus
    ).subscribe({
      next: response => {
        console.log('[STATUS SUCCESS]', response);

        if (!response.success) {
          this.errorMessage =
            response.message || 'Không thể cập nhật trạng thái.';
          return;
        }

        this.successMessage = 'Cập nhật trạng thái thành công.';

        this.loadServices();
        this.closeModal();
      },

      error: error => {
        console.error('[STATUS ERROR]', error);

        this.errorMessage =
          error.error?.message ||
          'Không thể cập nhật trạng thái dịch vụ.';
      }
    });
  }

  // =========================
  // DELETE SERVICE
  // =========================

  deleteService(service: CareService): void {
    const confirmed = confirm(
      `Bạn có chắc chắn muốn xóa dịch vụ "${service.name}" không?\n\nThao tác này sẽ xóa dữ liệu dịch vụ trong hệ thống.`
    );

    if (!confirmed) {
      return;
    }

    this.serviceApi.deleteService(
      Number(service.id)
    ).subscribe({
      next: response => {
        console.log('[DELETE SUCCESS]', response);

        if (!response.success) {
          this.errorMessage =
            response.message || 'Không thể xóa dịch vụ.';
          return;
        }

        this.successMessage = 'Xóa dịch vụ thành công.';

        this.closeModal();
        this.loadServices();
      },

      error: error => {
        console.error('[DELETE ERROR]', error);

        this.errorMessage =
          error.error?.message ||
          'Xóa dịch vụ thất bại.';
      }
    });
  }

  // =========================
  // CLOSE MODAL
  // =========================

  closeModal(): void {
    this.showModal = false;
    this.showDetail = false;
    this.isEditing = false;
    this.selectedService = null;

    this.resetForm();
  }

  resetForm(): void {
    this.form = {
      category_id: null,
      name: '',
      description: '',
      price_per_hour: 0
    };
  }

  clearMessages(): void {
    this.errorMessage = '';
    this.successMessage = '';
  }
}
