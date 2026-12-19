import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

type ServiceStatus = 'Đang hoạt động' | 'Ngừng hoạt động';

interface CareService {
  id: number;
  category_id: number;
  name: string;
  category: string;
  description: string;
  status: ServiceStatus;
}

interface ServicePackage {
  id: number;
  care_service_id: number;
  name: string;
  description: string;
  price_per_hour: number;
}

@Component({
  selector: 'app-service-management',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './service-management.html',
  styleUrl: './service-management.scss'
})
export class ServiceManagement implements OnInit {

  services: CareService[] = [];
  packages: ServicePackage[] = [];

  loading = false;
  deletingId: number | null = null;
  errorMessage = '';

  showPackagesModal = false;
  showPackageForm = false;
  selectedService: CareService | null = null;

  isEditingPackage = false;
  editingPackageId: number | null = null;

  packageForm = {
    name: '',
    description: '',
    price_per_hour: 0
  };

  ngOnInit(): void {
    this.loadMockData();
  }

  // Dữ liệu dịch vụ mẫu
  loadMockData(): void {
    this.loading = true;

    this.services = [
      {
        id: 1,
        category_id: 1,
        name: 'Chăm sóc người cao tuổi cơ bản',
        category: 'Chăm sóc người cao tuổi',
        description: 'Hỗ trợ sinh hoạt và chăm sóc sức khỏe hằng ngày.',
        status: 'Đang hoạt động'
      },
      {
        id: 2,
        category_id: 1,
        name: 'Chăm sóc người cao tuổi chuyên sâu',
        category: 'Chăm sóc người cao tuổi',
        description: 'Chăm sóc và theo dõi sức khỏe chuyên sâu.',
        status: 'Đang hoạt động'
      },
      {
        id: 3,
        category_id: 2,
        name: 'Chăm sóc người bệnh tại nhà',
        category: 'Chăm sóc người bệnh',
        description: 'Hỗ trợ người bệnh trong quá trình hồi phục.',
        status: 'Đang hoạt động'
      },
      {
        id: 4,
        category_id: 2,
        name: 'Hỗ trợ phục hồi sau bệnh',
        category: 'Chăm sóc người bệnh',
        description: 'Hỗ trợ sinh hoạt và phục hồi thể trạng.',
        status: 'Đang hoạt động'
      },
      {
        id: 5,
        category_id: 3,
        name: 'Chăm sóc mẹ sau sinh',
        category: 'Chăm sóc mẹ và bé',
        description: 'Hỗ trợ chăm sóc mẹ trong giai đoạn sau sinh.',
        status: 'Đang hoạt động'
      },
      {
        id: 6,
        category_id: 3,
        name: 'Chăm sóc trẻ sơ sinh',
        category: 'Chăm sóc mẹ và bé',
        description: 'Hỗ trợ chăm sóc trẻ sơ sinh tại nhà.',
        status: 'Đang hoạt động'
      },
      {
        id: 7,
        category_id: 4,
        name: 'Hỗ trợ việc nhà',
        category: 'Hỗ trợ sinh hoạt',
        description: 'Hỗ trợ dọn dẹp và sắp xếp nhà cửa.',
        status: 'Ngừng hoạt động'
      },
      {
        id: 8,
        category_id: 4,
        name: 'Hỗ trợ sinh hoạt hằng ngày',
        category: 'Hỗ trợ sinh hoạt',
        description: 'Hỗ trợ các hoạt động sinh hoạt thường ngày.',
        status: 'Đang hoạt động'
      }
    ];

    // Tạo 3 gói mẫu cho mỗi dịch vụ
    this.packages = this.services.flatMap(service => [
      {
        id: service.id * 100 + 1,
        care_service_id: service.id,
        name: 'Gói cơ bản',
        description: 'Phù hợp với nhu cầu chăm sóc cơ bản.',
        price_per_hour: 100000
      },
      {
        id: service.id * 100 + 2,
        care_service_id: service.id,
        name: 'Gói tiêu chuẩn',
        description: 'Dành cho nhu cầu chăm sóc thường xuyên.',
        price_per_hour: 150000
      },
      {
        id: service.id * 100 + 3,
        care_service_id: service.id,
        name: 'Gói cao cấp',
        description: 'Dành cho nhu cầu chăm sóc chuyên sâu.',
        price_per_hour: 200000
      }
    ]);

    this.loading = false;
    this.errorMessage = '';
  }

  // Hàm xử lý nút Thử lại trong HTML
  loadServices(): void {
    this.loadMockData();
  }

  get activeCount(): number {
    return this.services.filter(
      item => item.status === 'Đang hoạt động'
    ).length;
  }

  get inactiveCount(): number {
    return this.services.filter(
      item => item.status === 'Ngừng hoạt động'
    ).length;
  }

  get selectedPackages(): ServicePackage[] {
    if (!this.selectedService) return [];

    return this.packages.filter(
      item => item.care_service_id === this.selectedService!.id
    );
  }

  // Mở popup hiển thị các gói
  openPackages(service: CareService): void {
    this.selectedService = service;
    this.showPackagesModal = true;
    this.showPackageForm = false;
    this.resetPackageForm();
  }

  closePackagesModal(): void {
    this.showPackagesModal = false;
    this.showPackageForm = false;
    this.selectedService = null;
    this.resetPackageForm();
  }

  // Mở form thêm gói
  openAddPackageForm(): void {
    this.isEditingPackage = false;
    this.editingPackageId = null;
    this.resetPackageForm();
    this.showPackageForm = true;
  }

  // Mở form sửa gói
  editPackage(item: ServicePackage): void {
    this.isEditingPackage = true;
    this.editingPackageId = item.id;

    this.packageForm = {
      name: item.name,
      description: item.description,
      price_per_hour: item.price_per_hour
    };

    this.showPackageForm = true;
  }

  resetPackageForm(): void {
    this.packageForm = {
      name: '',
      description: '',
      price_per_hour: 0
    };
  }

  // Thêm hoặc cập nhật gói trên Frontend
  savePackage(): void {
    if (!this.selectedService) return;

    if (
      !this.packageForm.name.trim() ||
      !Number.isFinite(Number(this.packageForm.price_per_hour)) ||
      Number(this.packageForm.price_per_hour) <= 0
    ) {
      alert('Vui lòng nhập tên gói và giá tiền hợp lệ!');
      return;
    }

    const data: ServicePackage = {
      id: this.editingPackageId ??
        Math.max(0, ...this.packages.map(item => item.id)) + 1,
      care_service_id: this.selectedService.id,
      name: this.packageForm.name.trim(),
      description: this.packageForm.description.trim(),
      price_per_hour: Number(this.packageForm.price_per_hour)
    };

    if (this.isEditingPackage) {
      this.packages = this.packages.map(item =>
        item.id === data.id ? data : item
      );
    } else {
      this.packages = [...this.packages, data];
    }

    this.showPackageForm = false;
    this.resetPackageForm();
  }

  // Xóa gói trên Frontend
  deletePackage(id: number): void {
    if (!confirm('Bạn có chắc chắn muốn xóa gói này không?')) {
      return;
    }

    this.packages = this.packages.filter(
      item => item.id !== id
    );
  }

  // Xóa dịch vụ trên Frontend
  deleteService(id: number): void {
    const service = this.services.find(item => item.id === id);

    if (!service || this.deletingId !== null) return;

    if (!confirm(`Bạn có chắc chắn muốn xóa dịch vụ "${service.name}" không?`)) {
      return;
    }

    this.deletingId = id;

    this.services = this.services.filter(
      item => item.id !== id
    );

    // Xóa luôn các gói thuộc dịch vụ đó
    this.packages = this.packages.filter(
      item => item.care_service_id !== id
    );

    if (this.selectedService?.id === id) {
      this.closePackagesModal();
    }

    this.deletingId = null;
  }
}