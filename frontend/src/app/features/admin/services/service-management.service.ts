
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface CareCategory {
  id: number;
  name: string;
  description: string | null;
  is_active: number | boolean;
}

export interface CareService {
  id: number;
  category_id: number;
  category_name: string;
  name: string;
  description: string | null;
  price_per_hour: number;
  service_status: 'ACTIVE' | 'INACTIVE';
}

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
}

@Injectable({
  providedIn: 'root'
})
export class ServiceManagementService {
  private apiUrl = 'http://localhost:3004/api/care';

  constructor(private http: HttpClient) {}

  getCategories(): Observable<ApiResponse<CareCategory[]>> {
    return this.http.get<ApiResponse<CareCategory[]>>(
      `${this.apiUrl}/categories`
    );
  }

  getServices(): Observable<ApiResponse<CareService[]>> {
    return this.http.get<ApiResponse<CareService[]>>(
      `${this.apiUrl}/services`
    );
  }

  createService(data: {
    category_id: number;
    name: string;
    description: string;
    price_per_hour: number;
  }): Observable<ApiResponse<CareService>> {
    return this.http.post<ApiResponse<CareService>>(
      `${this.apiUrl}/services`,
      data
    );
  }

  updateService(
    id: number,
    data: {
      category_id: number;
      name: string;
      description: string;
      price_per_hour: number;
    }
  ): Observable<ApiResponse<CareService>> {
    return this.http.put<ApiResponse<CareService>>(
      `${this.apiUrl}/services/${id}`,
      data
    );
  }

  deleteService(id: number): Observable<ApiResponse<null>> {
    return this.http.delete<ApiResponse<null>>(
      `${this.apiUrl}/services/${id}`
    );
  }
}
