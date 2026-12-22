import {
  Component,
  OnInit,
  DestroyRef,
  inject,
  signal
} from '@angular/core';

import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';

import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs/operators';

import {
  StatisticsService,
  StatisticsOverview
} from '../../statistics/statistics.service';

@Component({
  selector: 'app-admin-dashboard',

  standalone: true,

  imports: [
    CommonModule,
    RouterLink
  ],

  templateUrl: './admin-dashboard.html',

  styleUrl: './admin-dashboard.scss'
})
export class AdminDashboard implements OnInit {

  private readonly statisticsService =
    inject(StatisticsService);

  private readonly destroyRef =
    inject(DestroyRef);

  readonly currentYear = new Date().getFullYear();

  readonly currentDate = new Date().toLocaleDateString(
    'vi-VN',
    {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      year: 'numeric'
    }
  );

  readonly loading = signal(false);

  readonly errorMessage = signal('');

  readonly statisticsData =
    signal<StatisticsOverview | null>(null);

  // ==========================
  // THAO TÁC NHANH
  // ==========================

  readonly quickActions = [
    {
      title: 'Quản lý tài khoản',
      description: 'Khách hàng, nhân viên và hồ sơ',
      icon: '👥',
      color: 'purple',
      route: '/admin/accounts'
    },
    {
      title: 'Quản lý đơn hàng',
      description: 'Theo dõi và xử lý lịch đặt',
      icon: '📋',
      color: 'blue',
      route: '/admin/orders'
    },
    {
      title: 'Quản lý dịch vụ',
      description: 'Danh mục và giá dịch vụ chăm sóc',
      icon: '🩺',
      color: 'green',
      route: '/admin/services'
    },
    {
      title: 'Thống kê & báo cáo',
      description: 'Doanh thu và xuất báo cáo',
      icon: '📊',
      color: 'orange',
      route: '/admin/reports'
    }
  ];

  ngOnInit(): void {

    this.loadDashboard();
  }

  // ==========================
  // TẢI DỮ LIỆU DASHBOARD
  // ==========================

  loadDashboard(): void {

    if (this.loading()) {
      return;
    }

    this.loading.set(true);

    this.errorMessage.set('');

    this.statisticsData.set(null);

    this.statisticsService
      .getOverview(this.currentYear)

      .pipe(

        takeUntilDestroyed(this.destroyRef),

        finalize(() => {
          this.loading.set(false);
        })
      )

      .subscribe({

        next: response => {

          this.statisticsData.set(response);
        },

        error: error => {

          console.error('[DASHBOARD]', error);

          this.errorMessage.set(
            'Không thể tải dữ liệu tổng quan. Vui lòng kiểm tra kết nối hệ thống.'
          );
        }
      });
  }

  // ==========================
  // ĐỊNH DẠNG DỮ LIỆU
  // ==========================

  formatNumber(
    value: number,
    digits = 2
  ): string {

    return Number(value).toLocaleString(
      'vi-VN',
      {
        maximumFractionDigits: digits
      }
    );
  }

  formatCount(
    value: number | null | undefined
  ): string {

    return value == null

      ? '—'

      : this.formatNumber(value, 0);
  }

  formatMoney(
    value: number | null | undefined
  ): string {

    if (value == null) {
      return '—';
    }

    if (value >= 1000000) {

      return this.formatNumber(
        value / 1000000,
        3
      ) + ' triệu';
    }

    return this.formatNumber(value, 0) + ' đ';
  }

  // ==========================
  // CÁC THẺ THỐNG KÊ
  // ==========================

  get summary() {

    const data = this.statisticsData()?.summary;

    return [
      {
        title: 'Khách hàng đã đặt dịch vụ',

        value: this.formatCount(
          data?.totalCustomers
        ),

        icon: '👥',

        color: 'purple',

        description: `Trong năm ${this.currentYear}`,

        route: '/admin/accounts'
      },

      {
        title: 'Nhân viên chăm sóc',

        value: this.formatCount(
          data?.totalCaregivers
        ),

        icon: '👨‍⚕️',

        color: 'blue',

        description: 'Tổng hồ sơ trong hệ thống',

        route: '/admin/accounts'
      },

      {
        title: 'Tổng lịch đặt',

        value: this.formatCount(
          data?.totalBookings
        ),

        icon: '📅',

        color: 'orange',

        description: `Trong năm ${this.currentYear}`,

        route: '/admin/orders'
      },

      {
        title: 'Doanh thu năm',

        value: this.formatMoney(
          data?.totalRevenue
        ),

        icon: '💰',

        color: 'green',

        description: 'Doanh thu đã thanh toán',

        route: '/admin/reports'
      }
    ];
  }

  get dataWarnings(): string[] {

    return this.statisticsData()?.dataWarnings ?? [];
  }

  get bookingAvailable(): boolean {

    return this.statisticsData()
      ?.summary.totalBookings != null;
  }

  get revenueAvailable(): boolean {

    return this.statisticsData()
      ?.summary.totalRevenue != null;
  }

  get totalBookings(): number {

    return this.statisticsData()
      ?.summary.totalBookings ?? 0;
  }

  get annualRevenue(): number {

    return this.statisticsData()
      ?.summary.totalRevenue ?? 0;
  }

  // ==========================
  // TRẠNG THÁI LỊCH ĐẶT
  // ==========================

  get bookingStats() {

    const statuses = [
      {
        label: 'Chờ xác nhận',
        status: 'PENDING',
        color: '#f59e0b'
      },
      {
        label: 'Đã xác nhận',
        status: 'CONFIRMED',
        color: '#3b82f6'
      },
      {
        label: 'Đang thực hiện',
        status: 'IN_PROGRESS',
        color: '#8b5cf6'
      },
      {
        label: 'Đã hoàn thành',
        status: 'COMPLETED',
        color: '#16a34a'
      },
      {
        label: 'Đã hủy',
        status: 'CANCELLED',
        color: '#ef4444'
      }
    ];

    const data = this.statisticsData();

    return statuses.map(item => {

      const value =
        data?.bookingStatuses.find(
          status => status.status === item.status
        )?.total ?? 0;

      return {
        ...item,

        value,

        percentage: this.totalBookings > 0

          ? value / this.totalBookings * 100

          : 0
      };
    });
  }

  // ==========================
  // DOANH THU 12 THÁNG
  // ==========================

  get revenueStats() {

    const revenues =
      this.statisticsData()?.revenueByMonth ?? [];

    return Array.from(
      { length: 12 },

      (_, index) => {

        const amount = Number(

          revenues.find(
            item => Number(item.month) === index + 1
          )?.total ?? 0
        );

        return {
          month: `T${index + 1}`,
          amount,
          value: amount / 1000000
        };
      }
    );
  }

  get maxRevenue(): number {

    const max = Math.max(
      ...this.revenueStats.map(item => item.amount),
      0
    );

    return max > 0 ? max : 1;
  }
}