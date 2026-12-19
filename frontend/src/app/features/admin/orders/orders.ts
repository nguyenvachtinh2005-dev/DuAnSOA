import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

type OrderStatus =
  | 'Chờ xác nhận'
  | 'Đã xác nhận'
  | 'Đang thực hiện'
  | 'Hoàn thành'
  | 'Đã hủy';

interface CareOrder {
  id: string;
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
  status: OrderStatus;
  note: string;
}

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

  statusOptions = [
    'Tất cả',
    'Chờ xác nhận',
    'Đã xác nhận',
    'Đang thực hiện',
    'Hoàn thành',
    'Đã hủy',
  ];

  ngOnInit(): void {
    this.loadMockOrders();
  }

  loadMockOrders(): void {
    this.orders = [
      {
        id: 'DH001',
        customerName: 'Nguyễn Thị Lan',
        phone: '0901234567',
        serviceName: 'Chăm sóc người cao tuổi',
        caregiverName: 'Trần Thị Hoa',
        bookingDate: '2026-12-18',
        startDate: '2026-12-20',
        startTime: '08:00',
        duration: 4,
        address: 'Quận 1, TP. Hồ Chí Minh',
        totalAmount: 600000,
        status: 'Chờ xác nhận',
        note: 'Người cao tuổi cần hỗ trợ đi lại.',
      },
      {
        id: 'DH002',
        customerName: 'Trần Văn Minh',
        phone: '0912345678',
        serviceName: 'Chăm sóc người bệnh tại nhà',
        caregiverName: 'Lê Thị Mai',
        bookingDate: '2026-12-17',
        startDate: '2026-12-20',
        startTime: '09:00',
        duration: 6,
        address: 'Quận Bình Thạnh, TP. Hồ Chí Minh',
        totalAmount: 900000,
        status: 'Đã xác nhận',
        note: 'Cần theo dõi sức khỏe định kỳ.',
      },
      {
        id: 'DH003',
        customerName: 'Phạm Thị Hương',
        phone: '0923456789',
        serviceName: 'Chăm sóc mẹ sau sinh',
        caregiverName: 'Nguyễn Thị Hạnh',
        bookingDate: '2026-12-16',
        startDate: '2026-12-19',
        startTime: '07:30',
        duration: 3,
        address: 'TP. Thủ Đức, TP. Hồ Chí Minh',
        totalAmount: 450000,
        status: 'Đang thực hiện',
        note: 'Hỗ trợ chăm sóc mẹ và bé.',
      },
      {
        id: 'DH004',
        customerName: 'Lê Văn Thành',
        phone: '0934567890',
        serviceName: 'Hỗ trợ phục hồi sau bệnh',
        caregiverName: 'Phạm Văn Nam',
        bookingDate: '2026-12-15',
        startDate: '2026-12-18',
        startTime: '14:00',
        duration: 2,
        address: 'Quận 3, TP. Hồ Chí Minh',
        totalAmount: 300000,
        status: 'Hoàn thành',
        note: 'Hỗ trợ vận động nhẹ.',
      },
      {
        id: 'DH005',
        customerName: 'Hoàng Thị Mai',
        phone: '0945678901',
        serviceName: 'Chăm sóc trẻ sơ sinh',
        caregiverName: 'Võ Thị Ngọc',
        bookingDate: '2026-12-14',
        startDate: '2026-12-19',
        startTime: '10:00',
        duration: 5,
        address: 'Quận 7, TP. Hồ Chí Minh',
        totalAmount: 750000,
        status: 'Đã hủy',
        note: 'Khách hàng đã yêu cầu hủy đơn.',
      },
      {
        id: 'DH006',
        customerName: 'Đặng Văn Hùng',
        phone: '0956789012',
        serviceName: 'Hỗ trợ việc nhà',
        caregiverName: 'Nguyễn Văn Bình',
        bookingDate: '2026-12-18',
        startDate: '2026-12-21',
        startTime: '08:30',
        duration: 4,
        address: 'Quận 5, TP. Hồ Chí Minh',
        totalAmount: 500000,
        status: 'Chờ xác nhận',
        note: 'Hỗ trợ dọn dẹp và sinh hoạt.',
      },
    ];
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
    return this.orders.filter(order => order.status === status).length;
  }

  formatCurrency(amount: number): string {
    return amount.toLocaleString('vi-VN') + 'đ';
  }

  openDetail(order: CareOrder): void {
    this.selectedOrder = order;
  }

  closeDetail(): void {
    this.selectedOrder = null;
  }

  updateStatus(order: CareOrder, status: string): void {
    if (!this.statusOptions.includes(status) || status === 'Tất cả') {
      return;
    }

    order.status = status as OrderStatus;
  }

  getStatusClass(status: OrderStatus): string {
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
