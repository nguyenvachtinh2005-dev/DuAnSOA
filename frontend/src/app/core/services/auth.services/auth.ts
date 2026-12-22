import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { LoginData, LoginRequest } from '../../models/auth.model';
import { ApiResponse } from '../../models/api.model';
import { decodeJwtPayload } from './admin-access.util';

export type LoginApiResult = LoginData | ApiResponse<LoginData>;

@Injectable({
  providedIn: 'root',
})
export class Auth {

  private readonly http = inject(HttpClient);

  private readonly apiUrl = 'http://localhost:3000/api/auth';

  private readonly tokenKey = 'soa_admin_token';
  private readonly roleKey = 'soa_admin_role';

  // Đăng nhập qua API Gateway
  login(payload: LoginRequest): Observable<LoginApiResult> {

    return this.http.post<LoginApiResult>(
      `${this.apiUrl}/login`,
      payload
    );
  }

  // Lưu phiên đăng nhập
  setSession(token: string, role?: string): boolean {

    const claims = decodeJwtPayload(token);

    if (
      !claims ||
      claims.role?.toUpperCase() !== 'ADMIN' ||
      (role && role.toUpperCase() !== 'ADMIN') ||
      (
        typeof claims.exp === 'number' &&
        Date.now() >= claims.exp * 1000
      )
    ) {
      this.logout();
      return false;
    }

    // Token cho trang đăng nhập và Auth Guard
    localStorage.setItem(this.tokenKey, token);

    // Đồng bộ token cho các trang quản lý
    localStorage.setItem('token', token);

    localStorage.setItem(this.roleKey, 'ADMIN');

    localStorage.removeItem('access_token');
    sessionStorage.removeItem('access_token');

    return true;
  }

  // Lấy dữ liệu đăng nhập
  extractLoginData(res: LoginApiResult): LoginData {

    if (res && 'data' in res && res.data) {
      return res.data;
    }

    return res as LoginData;
  }

  // Lấy thông báo từ API
  extractMessage(res: LoginApiResult): string | undefined {

    if (
      res &&
      'message' in res &&
      typeof res.message === 'string'
    ) {
      return res.message;
    }

    return undefined;
  }

  // Lấy token
  getToken(): string | null {
    return localStorage.getItem(this.tokenKey);
  }

  // Lấy quyền tài khoản
  getRole(): string | null {
    return localStorage.getItem(this.roleKey);
  }

  // Kiểm tra đăng nhập ADMIN
  isAdminAuthenticated(): boolean {

    const token = this.getToken();

    if (!token || !token.trim()) {
      this.logout();
      return false;
    }

    const claims = decodeJwtPayload(token);

    if (!claims) {
      this.logout();
      return false;
    }

    // Kiểm tra token hết hạn
    if (
      typeof claims.exp === 'number' &&
      Date.now() >= claims.exp * 1000
    ) {
      this.logout();
      return false;
    }

    // Kiểm tra quyền ADMIN
    if (claims.role?.toUpperCase() !== 'ADMIN') {
      this.logout();
      return false;
    }

    // Đồng bộ phiên đăng nhập hiện tại
    localStorage.setItem('token', token);

    return true;
  }

  // Đăng xuất
  logout(): void {

    localStorage.removeItem(this.tokenKey);
    localStorage.removeItem(this.roleKey);

    localStorage.removeItem('token');
    localStorage.removeItem('access_token');

    sessionStorage.removeItem(this.tokenKey);
    sessionStorage.removeItem(this.roleKey);
    sessionStorage.removeItem('token');
    sessionStorage.removeItem('access_token');
  }
}