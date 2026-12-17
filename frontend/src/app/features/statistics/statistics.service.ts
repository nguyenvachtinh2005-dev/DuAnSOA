
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface StatisticsOverview {
  success: boolean;
  year: number;

  summary: {
    totalCustomers: number;
    totalCaregivers: number;
    approvedCaregivers: number;
    totalBookings: number;
    completedBookings: number;
    pendingBookings: number;
    cancelledBookings: number;
    inProgressBookings: number;
    totalRevenue: number;
  };

  revenueByMonth: {
    month: number;
    total: number;
  }[];

  bookingsByMonth: {
    month: number;
    total: number;
  }[];

  bookingStatuses: {
    status: string;
    total: number;
  }[];
}

@Injectable({
  providedIn: 'root'
})
export class StatisticsService {

  private apiUrl = 'http://localhost:3012/api/statistics';

  constructor(private http: HttpClient) {}

  getOverview(year: number): Observable<StatisticsOverview> {
    return this.http.get<StatisticsOverview>(
      `${this.apiUrl}/overview?year=${year}`
    );
  }
}
