import {
  Component,
  OnInit,
  OnDestroy,
  ChangeDetectorRef
} from '@angular/core';

import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';

import {
  StatisticsService,
  StatisticsOverview
} from './statistics.service';

interface ReportSection {
  title: string;
  headers: string[];
  rows: (string | number)[][];
}

@Component({
  selector: 'app-statistics',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './statistics.html',
  styleUrl: './statistics.scss'
})
export class StatisticsComponent implements OnInit, OnDestroy {

  selectedYear = new Date().getFullYear();

  years = Array.from(
    { length: 3 },
    (_, index) => new Date().getFullYear() - index
  );

  loading = false;
  errorMessage = '';

  toastMessage = '';
  toastType: 'success' | 'error' | 'warning' = 'success';

  statisticsData: StatisticsOverview | null = null;

  private toastTimer?: ReturnType<typeof setTimeout>;
  private destroy$ = new Subject<void>();
  private requestId = 0;

  constructor(
    private statisticsService: StatisticsService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.loadStatistics();
  }

  ngOnDestroy(): void {

    this.requestId++;

    this.destroy$.next();
    this.destroy$.complete();

    clearTimeout(this.toastTimer);
  }

  // ==============================
  // TẢI DỮ LIỆU THỐNG KÊ
  // ==============================

  loadStatistics(): void {

    const currentRequestId = ++this.requestId;
    const year = this.selectedYear;

    this.loading = true;
    this.errorMessage = '';
    this.statisticsData = null;

    this.cdr.markForCheck();

    this.statisticsService.getOverview(year)
      .pipe(
        takeUntil(this.destroy$),

        finalize(() => {

          if (currentRequestId === this.requestId) {

            this.loading = false;

            this.cdr.markForCheck();
          }
        })
      )
      .subscribe({

        next: response => {

          if (currentRequestId !== this.requestId) {
            return;
          }

          if (Number(response.year) !== year) {

            this.errorMessage =
              'Dữ liệu trả về không đúng năm thống kê.';

            this.showToast(this.errorMessage, 'error');

            return;
          }

          this.statisticsData = response;

          if (response.dataWarnings.length > 0) {

            this.showToast(
              'Một số dữ liệu thống kê chưa đầy đủ.',
              'warning'
            );
          }

          this.cdr.markForCheck();
        },

        error: error => {

          if (currentRequestId !== this.requestId) {
            return;
          }

          console.error('[STATISTICS]', error);

          this.errorMessage =
            'Không thể tải dữ liệu thống kê.';

          this.showToast(this.errorMessage, 'error');

          this.cdr.markForCheck();
        }
      });
  }

  // ==============================
  // THAY ĐỔI NĂM
  // ==============================

  onYearChange(value: number): void {

    const year = Number(value);

    if (
      !this.years.includes(year) ||
      year === this.selectedYear
    ) {
      return;
    }

    this.selectedYear = year;

    this.loadStatistics();
  }

  // ==============================
  // THÔNG BÁO TOAST
  // ==============================

  showToast(
    message: string,
    type: 'success' | 'error' | 'warning' = 'success'
  ): void {

    clearTimeout(this.toastTimer);

    this.toastMessage = message;
    this.toastType = type;

    this.cdr.markForCheck();

    this.toastTimer = setTimeout(() => {

      this.toastMessage = '';

      this.cdr.markForCheck();

    }, 3000);
  }

  closeToast(): void {

    clearTimeout(this.toastTimer);

    this.toastMessage = '';

    this.cdr.markForCheck();
  }

  // ==============================
  // ĐỊNH DẠNG SỐ
  // ==============================

  formatNumber(
    value: number,
    digits = 6
  ): string {

    return Number(value).toLocaleString('vi-VN', {
      maximumFractionDigits: digits
    });
  }

  formatTotal(
    value: number | null | undefined
  ): string {

    return value == null
      ? '—'
      : this.formatNumber(value);
  }

  // ==============================
  // THỐNG KÊ TỔNG QUAN
  // ==============================

  get summary() {

    const data = this.statisticsData?.summary;

    return [
      {
        title: 'Khách hàng đã đặt dịch vụ',
        value: this.formatTotal(data?.totalCustomers),
        icon: '👥',
        color: 'purple',
        description: `Trong năm ${this.selectedYear}`
      },
      {
        title: 'Tổng nhân viên',
        value: this.formatTotal(data?.totalCaregivers),
        icon: '👨‍⚕️',
        color: 'blue',
        description: 'Hồ sơ nhân viên trong hệ thống'
      },
      {
        title: 'Tổng lịch đặt',
        value: this.formatTotal(data?.totalBookings),
        icon: '📅',
        color: 'orange',
        description: `Trong năm ${this.selectedYear}`
      },
      {
        title: 'Doanh thu năm',
        value: data?.totalRevenue == null
          ? '—'
          : this.formatNumber(data.totalRevenue) + 'đ',
        icon: '💰',
        color: 'green',
        description: 'Doanh thu đã thanh toán'
      }
    ];
  }

  get totalBookings(): number {

    return this.statisticsData?.summary.totalBookings ?? 0;
  }

  get bookingAvailable(): boolean {

    return this.statisticsData?.summary.totalBookings != null;
  }

  get revenueAvailable(): boolean {

    return this.statisticsData?.summary.totalRevenue != null;
  }

  get dataWarnings(): string[] {

    return this.statisticsData?.dataWarnings ?? [];
  }

  // ==============================
  // THỐNG KÊ LỊCH ĐẶT
  // ==============================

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

    return statuses.map(item => {

      const value =
        this.statisticsData?.bookingStatuses.find(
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

  // ==============================
  // DOANH THU THEO THÁNG
  // ==============================

  get revenueStats() {

    const monthlyRevenue =
      this.statisticsData?.revenueByMonth ?? [];

    return Array.from(
      { length: 12 },
      (_, index) => {

        const amount = Number(
          monthlyRevenue.find(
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

  get annualRevenue(): number {

    return this.statisticsData?.summary.totalRevenue ?? 0;
  }

  get maxRevenue(): number {

    const maximum = Math.max(
      ...this.revenueStats.map(item => item.value),
      0
    );

    return maximum > 0 ? maximum : 1;
  }

  // ==============================
  // TĂNG TRƯỞNG DOANH THU MoM
  // ==============================

  get revenueGrowth() {

    const stats = this.revenueStats;

    return stats.map((item, index) => {

      const previous =
        index > 0
          ? stats[index - 1].value
          : null;

      const growth =
        previous !== null && previous > 0
          ? (item.value - previous) / previous * 100
          : null;

      return {
        ...item,
        growth
      };
    });
  }

  get minGrowth(): number {

    const values = this.revenueGrowth
      .map(item => item.growth)
      .filter(
        (value): value is number => value !== null
      );

    return Math.min(0, ...values);
  }

  get maxGrowth(): number {

    const values = this.revenueGrowth
      .map(item => item.growth)
      .filter(
        (value): value is number => value !== null
      );

    return Math.max(0, ...values);
  }

  // Tọa độ đường tăng trưởng
  get revenueGrowthPoints() {

    const min = this.minGrowth;
    const max = this.maxGrowth;
    const range = max - min;

    return this.revenueGrowth

      .map((item, index) => {

        if (item.growth === null) {

          return null;
        }

        return {
          index,
          month: item.month,
          growth: item.growth,

          x: 50 + index * 100,

          y: range > 0
            ? 200 - (item.growth - min) / range * 180
            : 110
        };
      })

      .filter(
        (point): point is NonNullable<typeof point> =>
          point !== null
      );
  }

  // Vẽ đường tăng trưởng màu hồng
  get revenueGrowthLine(): string {

    const points = this.revenueGrowthPoints;

    return points.map((point, index) => {

      const previous = points[index - 1];

      const command =
        index === 0 ||
        point.index !== previous.index + 1
          ? 'M'
          : 'L';

      return `${command} ${point.x} ${point.y}`;

    }).join(' ');
  }

  // ==============================
  // DỮ LIỆU XUẤT BÁO CÁO
  // ==============================

  private getReportSections(): ReportSection[] {

    const data = this.statisticsData;

    if (!data) return [];

    const summary = data.summary;

    const displayValue = (
      value: number | null | undefined
    ): number | string =>
      value ?? 'Chưa có dữ liệu';

    const sections: ReportSection[] = [

      {
        title: 'I. THỐNG KÊ TỔNG QUAN',

        headers: ['Nội dung', 'Giá trị'],

        rows: [
          [
            'Khách hàng đã đặt dịch vụ',
            displayValue(summary.totalCustomers)
          ],
          [
            'Tổng hồ sơ nhân viên',
            displayValue(summary.totalCaregivers)
          ],
          [
            'Nhân viên đã được duyệt',
            displayValue(summary.approvedCaregivers)
          ],
          [
            'Tổng lịch đặt',
            displayValue(summary.totalBookings)
          ],
          [
            'Tổng giá trị đơn hàng (VNĐ)',
            displayValue(summary.totalBookingValue)
          ],
          [
            'Tổng doanh thu đã thanh toán (VNĐ)',
            displayValue(summary.totalRevenue)
          ]
        ]
      },

      {
        title: 'II. THỐNG KÊ TRẠNG THÁI LỊCH ĐẶT',

        headers: [
          'Trạng thái',
          'Số lượng',
          'Tỷ lệ (%)'
        ],

        rows: this.bookingStats.map(item => [

          item.label,

          this.bookingAvailable
            ? item.value
            : 'Chưa có dữ liệu',

          this.bookingAvailable
            ? Number(item.percentage.toFixed(2))
            : 'Chưa có dữ liệu'
        ])
      },

      {
        title: 'III. THỐNG KÊ THEO THÁNG',

        headers: [
          'Tháng',
          'Số đơn đặt',
          'Doanh thu (VNĐ)',
          'Tăng trưởng (%)'
        ],

        rows: this.revenueGrowth.map((item, index) => {

          const bookings = data.bookingsByMonth.find(
            month => Number(month.month) === index + 1
          );

          return [
            `Tháng ${index + 1}`,

            this.bookingAvailable
              ? bookings?.total ?? 0
              : 'Chưa có dữ liệu',

            this.revenueAvailable
              ? item.amount
              : 'Chưa có dữ liệu',

            this.revenueAvailable && item.growth !== null
              ? Number(item.growth.toFixed(2))
              : 'Không xác định'
          ];
        })
      }
    ];

    if (data.dataWarnings.length > 0) {

      sections.push({

        title: 'IV. CẢNH BÁO DỮ LIỆU',

        headers: ['Nội dung'],

        rows: data.dataWarnings.map(
          warning => [warning]
        )
      });
    }

    return sections;
  }

  // ==============================
  // XUẤT FILE EXCEL (CSV)
  // ==============================

  exportExcel(): void {

    if (!this.statisticsData || this.loading) {

      this.showToast(
        'Chưa có dữ liệu để xuất báo cáo.',
        'warning'
      );

      return;
    }

    const sections = this.getReportSections();

    const rows: (string | number)[][] = [

      ['BÁO CÁO THỐNG KÊ HOMECARE'],

      ['Năm thống kê', this.selectedYear],

      [
        'Ngày xuất báo cáo',
        new Date().toLocaleString('vi-VN')
      ],

      []
    ];

    sections.forEach(section => {

      rows.push([section.title]);
      rows.push(section.headers);

      section.rows.forEach(row => {
        rows.push(row);
      });

      rows.push([]);
    });

    const csvContent = rows.map(row =>

      row.map(value => {

        if (typeof value === 'number') {

          return String(value).replace('.', ',');
        }

        return `"${String(value).replace(/"/g, '""')}"`;

      }).join(';')

    ).join('\r\n');

    const blob = new Blob(
      ['\uFEFF', 'sep=;\r\n', csvContent],
      {
        type: 'text/csv;charset=utf-8;'
      }
    );

    const url = URL.createObjectURL(blob);

    const link = document.createElement('a');

    link.href = url;

    link.download =
      `BaoCaoThongKe_HomeCare_${this.selectedYear}.csv`;

    document.body.appendChild(link);

    link.click();

    document.body.removeChild(link);

    setTimeout(() => {
      URL.revokeObjectURL(url);
    }, 1000);

    this.showToast(
      'Đã yêu cầu tải file báo cáo Excel.'
    );
  }

  // ==============================
  // XUẤT BÁO CÁO PDF
  // ==============================

  exportPDF(): void {

    if (!this.statisticsData || this.loading) {

      this.showToast(
        'Chưa có dữ liệu để xuất báo cáo.',
        'warning'
      );

      return;
    }

    const printWindow = window.open(
      '',
      '_blank',
      'width=1000,height=800'
    );

    if (!printWindow) {

      this.showToast(
        'Vui lòng cho phép mở cửa sổ bật lên.',
        'error'
      );

      return;
    }

    const escapeHtml = (
      value: string | number
    ): string =>

      String(value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');

    const sections = this.getReportSections();

    const tables = sections.map(section => `

      <h2>${escapeHtml(section.title)}</h2>

      <table>

        <thead>
          <tr>

            ${section.headers.map(header => `
              <th>${escapeHtml(header)}</th>
            `).join('')}

          </tr>
        </thead>

        <tbody>

          ${section.rows.map(row => `

            <tr>

              ${row.map(value => `

                <td>
                  ${
                    typeof value === 'number'
                      ? value.toLocaleString('vi-VN')
                      : escapeHtml(value)
                  }
                </td>

              `).join('')}

            </tr>

          `).join('')}

        </tbody>

      </table>

    `).join('');

    const now = new Date();

    printWindow.document.open();

    printWindow.document.write(`

      <!DOCTYPE html>
      <html lang="vi">

      <head>

        <meta charset="UTF-8">

        <title>
          BaoCaoThongKe_HomeCare_${this.selectedYear}
        </title>

        <style>

          @page {
            size: A4;
            margin: 15mm;
          }

          * {
            box-sizing: border-box;
          }

          body {
            margin: 0;
            padding: 10px;
            font-family: Arial, sans-serif;
            font-size: 12px;
            color: #1e293b;
          }

          .report-header {
            text-align: center;
            padding-bottom: 20px;
            border-bottom: 2px solid #0f766e;
          }

          .brand {
            font-size: 25px;
            font-weight: bold;
            color: #0f766e;
          }

          h1 {
            margin: 15px 0 8px;
            font-size: 22px;
          }

          h2 {
            margin-top: 25px;
            margin-bottom: 12px;
            font-size: 14px;
            color: #0f766e;
            break-after: avoid;
          }

          p {
            line-height: 1.6;
          }

          table {
            width: 100%;
            border-collapse: collapse;
            margin-bottom: 15px;
          }

          th, td {
            border: 1px solid #cbd5e1;
            padding: 8px 10px;
            text-align: left;
          }

          th {
            color: white;
            background: #0f766e;
          }

          tbody tr:nth-child(even) {
            background: #f1f5f9;
          }

          tr {
            break-inside: avoid;
          }

          thead {
            display: table-header-group;
          }

          .signature {
            margin-top: 35px;
            text-align: right;
            break-inside: avoid;
          }

          .signature-content {
            display: inline-block;
            width: 220px;
            text-align: center;
          }

          @media print {

            body {
              -webkit-print-color-adjust: exact;
              print-color-adjust: exact;
            }
          }

        </style>

      </head>

      <body>

        <div class="report-header">

          <div class="brand">
            HOMECARE
          </div>

          <h1>BÁO CÁO THỐNG KÊ</h1>

          <p>
            Hệ thống quản lý dịch vụ chăm sóc tại nhà
          </p>

          <p>
            <strong>Năm thống kê:</strong>
            ${this.selectedYear}
          </p>

          <p>
            <strong>Ngày xuất báo cáo:</strong>
            ${now.toLocaleString('vi-VN')}
          </p>

        </div>

        ${tables}

        <div class="signature">

          <div class="signature-content">

            <p>
              Ngày ${now.getDate()}
              tháng ${now.getMonth() + 1}
              năm ${now.getFullYear()}
            </p>

            <strong>NGƯỜI LẬP BÁO CÁO</strong>

            <p>(Ký và ghi rõ họ tên)</p>

            <br><br><br>

          </div>

        </div>

      </body>

      </html>
    `);

    printWindow.document.close();

    setTimeout(() => {

      if (!printWindow.closed) {

        printWindow.focus();
        printWindow.print();
      }

    }, 300);
  }
}