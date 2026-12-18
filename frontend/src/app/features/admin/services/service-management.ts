
import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import {
  ServiceManagementService,
  CareService as ApiCareService,
  CareCategory
} from './service-management.service';

type ServiceStatus = 'Đang hoạt động' | 'Ngừng hoạt động';

interface CareService {
  id: number;
  category_id: number;
  name: string;
  category: string;
  price: number;
  description: string;
  status: ServiceStatus;
}

interface ServiceForm {
  category_id: number;
  name: string;
  category: string;
  price: number;
  description: string;
  status: ServiceStatus;
}

@Component({
  selector: 'app-service-management',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './service-management.html',
  styleUrl: './service-management.scss',
})
export class ServiceManagement implements OnInit {

  services: CareService[] = [];
  categories: CareCategory[] = [];

  loading = false;
  errorMessage = '';

  showForm = false;
  isEditing = false;
  editingId: number | null = null;

  form: ServiceForm = this.emptyForm();

  constructor(
    private serviceManagementService: ServiceManagementService
  ) {}

  ngOnInit(): void {
    this.loadCategories();
    this.loadServices();
  }

  emptyForm(): ServiceForm {
    return {
      category_id: 0,
      name: '',
      category: '',
      price: 0,
      description: '',
      status: 'Đang hoạt động'
    };
  }

  loadCategories(): void {
    this.serviceManagementService.getCategories().subscribe({
      next: (response) => {
        this.categories = response.data || [];
      },
      error: (error) => {
        console.error('Lỗi tải danh mục:', error);
      }
    });
  }

  loadServices(): void {
    this.loading = true;
    this.errorMessage = '';

    this.serviceManagementService.getServices().subscribe({
      next: (response) => {
        this.services = (response.data || []).map(
          (item: ApiCareService) => this.mapService(item)
        );

        this.loading = false;
      },
      error: (error) => {
        console.error('Lỗi tải dịch vụ:', error);

        this.errorMessage =
          'Không thể tải danh sách dịch vụ. Vui lòng kiểm tra Care Service.';

        this.loading = false;
      }
    });
  }

  mapService(item: ApiCareService): CareService {
    return {
      id: item.id,
      category_id: item.category_id,
      name: item.name,
      category: item.category_name,
      price: Number(item.price_per_hour),
      description: item.description || '',
      status: item.service_status === 'ACTIVE'
        ? 'Đang hoạt động'
        : 'Ngừng hoạt động'
    };
  }

  openAddForm(): void {
    this.isEditing = false;
    this.editingId = null;
    this.form = this.emptyForm();
    this.showForm = true;
  }

  editService(service: CareService): void {
    this.isEditing = true;
    this.editingId = service.id;

    this.form = {
      category_id: service.category_id,
      name: service.name,
      category: service.category,
      price: service.price,
      description: service.description,
      status: service.status
    };

    this.showForm = true;
  }

  saveService(): void {
    if (
      !this.form.name.trim() ||
      !this.form.category_id ||
      this.form.price <= 0
    ) {
      alert('Vui lòng nhập đầy đủ thông tin dịch vụ!');
      return;
    }

    const selectedCategory = this.categories.find(
      category => category.id === Number(this.form.category_id)
    );

    if (!selectedCategory) {
      alert('Vui lòng chọn danh mục hợp lệ!');
      return;
    }

    const serviceData: CareService = {
      id: this.isEditing && this.editingId !== null
        ? this.editingId
        : Math.max(0, ...this.services.map(s => s.id)) + 1,

      category_id: Number(this.form.category_id),
      name: this.form.name.trim(),
      category: selectedCategory.name,
      price: Number(this.form.price),
      description: this.form.description.trim(),

      status: this.isEditing && this.editingId !== null
        ? this.services.find(s => s.id === this.editingId)?.status
          || 'Đang hoạt động'
        : 'Đang hoạt động'
    };

    if (this.isEditing && this.editingId !== null) {
      this.services = this.services.map(service =>
        service.id === this.editingId ? serviceData : service
      );

      alert('Cập nhật dịch vụ thành công!');
    } else {
      this.services = [...this.services, serviceData];

      alert('Thêm dịch vụ thành công!');
    }

    this.closeForm();
  }

  deleteService(id: number): void {
    const confirmed = confirm(
      'Bạn có chắc chắn muốn xóa dịch vụ này không?'
    );

    if (!confirmed) {
      return;
    }

    this.services = this.services.filter(
      service => service.id !== id
    );

    alert('Xóa dịch vụ thành công!');
  }

  closeForm(): void {
    this.showForm = false;
    this.form = this.emptyForm();
  }
}
