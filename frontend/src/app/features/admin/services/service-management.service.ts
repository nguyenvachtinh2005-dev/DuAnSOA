import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface CareService {
  id: number;
  category_id: number;
  category_name?: string;
  name: string;
  description: string;
  price_per_hour: number;
  service_status: 'ACTIVE' | 'INACTIVE';
  created_at?: string;
  updated_at?: string;
}

export interface CareCategory {
  id: number;
  name: string;
  description?: string;
  is_active?: boolean | number;
}

export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data: T;
}

@Injectable({
  providedIn: 'root'
})
export class ServiceManagementService {

  // Kết nối thông qua API Gateway
  private readonly apiUrl = 'http://localhost:3000/api/care';

  constructor(private http: HttpClient) {}

  // Lấy token đăng nhập
  private getAuthOptions() {
    const token = localStorage.getItem('token');

    return {
      headers: new HttpHeaders(
        token
          ? { Authorization: `Bearer ${token}` }
          : {}
      )
    };
  }

  // Lấy danh sách dịch vụ
  getServices(): Observable<ApiResponse<CareService[]>> {
    return this.http.get<ApiResponse<CareService[]>>(
      `${this.apiUrl}/services`,
      this.getAuthOptions()
    );
  }

  // Lấy danh sách danh mục
  getCategories(): Observable<ApiResponse<CareCategory[]>> {
    return this.http.get<ApiResponse<CareCategory[]>>(
      `${this.apiUrl}/categories`,
      this.getAuthOptions()
    );
  }

  // Thêm dịch vụ
  createService(
    data: Partial<CareService>
  ): Observable<ApiResponse<CareService>> {

    return this.http.post<ApiResponse<CareService>>(
      `${this.apiUrl}/services`,
      data,
      this.getAuthOptions()
    );
  }

  // Cập nhật dịch vụ
  updateService(
    id: number,
    data: Partial<CareService>
  ): Observable<ApiResponse<CareService>> {

    if (!Number.isInteger(Number(id)) || Number(id) <= 0) {
      throw new Error('ID dịch vụ không hợp lệ.');
    }

    return this.http.put<ApiResponse<CareService>>(
      `${this.apiUrl}/services/${id}`,
      data,
      this.getAuthOptions()
    );
  }

  // Cập nhật trạng thái
  updateServiceStatus(
    id: number,
    status: 'ACTIVE' | 'INACTIVE'
  ): Observable<ApiResponse<CareService>> {

    return this.http.patch<ApiResponse<CareService>>(
      `${this.apiUrl}/services/${id}/status`,
      {
        service_status: status
      },
      this.getAuthOptions()
    );
  }

  // Xóa dịch vụ
  deleteService(
    id: number
  ): Observable<ApiResponse<null>> {

    return this.http.delete<ApiResponse<null>>(
      `${this.apiUrl}/services/${id}`,
      this.getAuthOptions()
    );
  }
}