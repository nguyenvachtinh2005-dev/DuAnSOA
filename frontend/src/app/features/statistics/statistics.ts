
import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';

import {
  StatisticsService,
  StatisticsOverview
} from './statistics.service';

@Component({
  selector: 'app-statistics',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './statistics.html',
  styleUrl: './statistics.scss'
})
export class StatisticsComponent implements OnInit, OnDestroy {

  selectedYear = 2026;
  years = [2024, 2025, 2026];

  loading = false;
  errorMessage = '';

  statisticsData: StatisticsOverview | null = null;

  private destroy$ = new Subject<void>();
  private requestId = 0;

  constructor(
    private statisticsService: StatisticsService
  ) {}

  ngOnInit(): void {
    this.loadStatistics();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  // Tải dữ liệu thống kê theo năm đang chọn
  loadStatistics(): void {
    const currentRequestId = ++this.requestId;
    const year = this.selectedYear;

    this.loading = true;
    this.errorMessage = '';

    this.statisticsService.getOverview(year)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => {
          if (currentRequestId === this.requestId) {
            this.loading = false;
          }
        })
      )
      .subscribe({
        next: (response) => {
          // Chỉ nhận kết quả của lần tải mới nhất
          if (currentRequestId !== this.requestId) {
            return;
          }

          this.statisticsData = response;
        },

        error: (error) => {
          if (currentRequestId !== this.requestId) {
            return;
          }

          console.error(
            'Lỗi lấy dữ liệu thống kê:',
            error
          );

          this.errorMessage =
            'Không thể tải dữ liệu thống kê. Vui lòng kiểm tra kết nối.';

          this.statisticsData = null;
        }
      });
  }

  // Thống kê tổng quan
  get summary() {
    const data = this.statisticsData?.summary;

    return [
      {
        title: 'Tổng khách hàng',
        value: (data?.totalCustomers ?? 0).toLocaleString('vi-VN'),
        icon: '👥'
      },
      {
        title: 'Tổng nhân viên',
        value: (data?.totalCaregivers ?? 0).toLocaleString('vi-VN'),
        icon: '👨‍⚕️'
      },
      {
        title: 'Tổng lịch đặt',
        value: (data?.totalBookings ?? 0).toLocaleString('vi-VN'),
        icon: '📅'
      },
      {
        title: 'Doanh thu năm',
        value: (data?.totalRevenue ?? 0).toLocaleString('vi-VN') + 'đ',
        icon: '💰'
      }
    ];
  }

  // Tổng số lịch đặt
  get totalBookings(): number {
    return this.statisticsData?.summary.totalBookings ?? 0;
  }

  // Thống kê trạng thái lịch đặt
  get bookingStats() {
    const data = this.statisticsData?.summary;

    return [
      {
        label: 'Chờ xác nhận',
        value: data?.pendingBookings ?? 0
      },
      {
        label: 'Đã xác nhận',
        value: this.getBookingStatus('CONFIRMED')
      },
      {
        label: 'Đang thực hiện',
        value: data?.inProgressBookings ?? 0
      },
      {
        label: 'Đã hoàn thành',
        value: data?.completedBookings ?? 0
      },
      {
        label: 'Đã hủy',
        value: data?.cancelledBookings ?? 0
      }
    ];
  }

  // Lấy số lượng booking theo trạng thái
  private getBookingStatus(status: string): number {
    return this.statisticsData?.bookingStatuses.find(
      item => item.status === status
    )?.total ?? 0;
  }

  // Tên các tháng
  private readonly monthNames = [
    'T1', 'T2', 'T3', 'T4',
    'T5', 'T6', 'T7', 'T8',
    'T9', 'T10', 'T11', 'T12'
  ];

  // Doanh thu từng tháng
  get revenueStats() {
    const monthlyRevenue =
      this.statisticsData?.revenueByMonth ?? [];

    return this.monthNames.map((month, index) => {
      const data = monthlyRevenue.find(
        item => Number(item.month) === index + 1
      );

      return {
        month,
        value: (Number(data?.total) || 0) / 1000000
      };
    });
  }

  // Tổng doanh thu năm (triệu đồng)
  getAnnualRevenue(): number {
    return this.revenueStats.reduce(
      (total, item) => total + item.value,
      0
    );
  }

  // Tính tỷ lệ tăng trưởng doanh thu MoM
  get revenueGrowth() {
    return this.revenueStats.map((item, index, arr) => {
      const previousRevenue = index > 0
        ? arr[index - 1].value
        : null;

      const growth =
        previousRevenue !== null && previousRevenue !== 0
          ? ((item.value - previousRevenue) / previousRevenue) * 100
          : null;

      return {
        ...item,
        growth
      };
    });
  }

  // Doanh thu lớn nhất
  get maxRevenue(): number {
    return Math.max(
      ...this.revenueStats.map(item => item.value),
      1
    );
  }

  // Tọa độ đường tăng trưởng
  get revenueGrowthPoints() {
    const validData = this.revenueGrowth.filter(
      item => item.growth !== null
    );

    if (validData.length === 0) {
      return [];
    }

    const growthValues = validData.map(
      item => item.growth as number
    );

    const minGrowth = Math.min(0, ...growthValues);
    const maxGrowth = Math.max(0, ...growthValues);
    const range = maxGrowth - minGrowth || 1;

    return validData.map(item => {
      const index = this.revenueStats.findIndex(
        revenue => revenue.month === item.month
      );

      const x = 50 + index * 100;

      const y = 180 - (
        ((item.growth! - minGrowth) / range) * 150
      );

      return {
        ...item,
        x,
        y
      };
    });
  }

  // Đường nối các điểm tăng trưởng
  get revenueGrowthLine(): string {
    return this.revenueGrowthPoints
      .map(point => `${point.x},${point.y}`)
      .join(' ');
  }

  // Thay đổi năm thống kê
  onYearChange(event: Event): void {
    const value = Number(
      (event.target as HTMLSelectElement).value
    );

    if (!this.years.includes(value)) {
      return;
    }

    if (value === this.selectedYear) {
      return;
    }

    this.selectedYear = value;

    // Xóa dữ liệu năm cũ trong lúc tải năm mới
    this.statisticsData = null;

    // Tải ngay dữ liệu của năm vừa chọn
    this.loadStatistics();
  }
}
