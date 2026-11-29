import { Injectable, signal, computed } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  ApiResponse,
  AuthResponse,
  DigiLockerPartnerCallbackResponse,
  DigiLockerPartnerSessionResponse,
  DigiLockerPartnerStatus,
  VisitorPassDto
} from '../models/models';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private apiUrl = `${environment.apiUrl}/auth`;

  // Signals for reactive state management
  currentUserSignal = signal<AuthResponse | null>(this.getStoredUser());

  isLoggedIn = computed(() => !!this.currentUserSignal());
  isAdmin = computed(() => this.currentUserSignal()?.role === 'ROLE_ADMIN');
  isHost = computed(() => this.currentUserSignal()?.role === 'ROLE_HOST');
  isVisitor = computed(() => this.currentUserSignal()?.role === 'ROLE_VISITOR');
  userName = computed(() => this.currentUserSignal()?.name || this.currentUserSignal()?.email || 'User');

  constructor(private http: HttpClient) {}

  private getStoredUser(): AuthResponse | null {
    const raw = localStorage.getItem('vms_user_info');
    if (!raw) return null;
    try {
      return JSON.parse(raw);
    } catch {
      return null;
    }
  }

  registerEmail(email: string): Observable<ApiResponse<{ email: string; message: string; devOtpPreview?: string }>> {
    return this.http.post<ApiResponse<any>>(`${this.apiUrl}/register-email`, { email });
  }

  verifyOtp(email: string, otp: string): Observable<ApiResponse<AuthResponse>> {
    return this.http.post<ApiResponse<AuthResponse>>(`${this.apiUrl}/verify-otp`, { email, otp }).pipe(
      tap(res => {
        if (res.success && res.data) {
          this.setSession(res.data);
        }
      })
    );
  }

  completeProfile(data: {
    email: string;
    firstName: string;
    lastName: string;
    phone: string;
    company?: string;
    purpose: string;
    hostId: number;
    visitDate?: string;
  }): Observable<ApiResponse<VisitorPassDto>> {
    return this.http.post<ApiResponse<VisitorPassDto>>(`${this.apiUrl}/complete-profile`, data);
  }

  getDigiLockerPartnerStatus(): Observable<ApiResponse<DigiLockerPartnerStatus>> {
    return this.http.get<ApiResponse<DigiLockerPartnerStatus>>(`${this.apiUrl}/digilocker/partner/status`);
  }

  createDigiLockerPartnerSession(
    email: string,
    passCode?: string,
    redirectUri?: string
  ): Observable<ApiResponse<DigiLockerPartnerSessionResponse>> {
    return this.http.post<ApiResponse<DigiLockerPartnerSessionResponse>>(`${this.apiUrl}/digilocker/partner/session`, {
      email,
      passCode,
      redirectUri
    });
  }

  authorizeDigiLockerSandboxPlatform(payload: {
    state: string;
    sessionId?: string;
    consentGranted: boolean;
    aadhaarLast4?: string;
    fullName?: string;
  }): Observable<ApiResponse<{ redirectUrl: string }>> {
    return this.http.post<ApiResponse<{ redirectUrl: string }>>(
      `${this.apiUrl}/digilocker/partner/platform/authorize`,
      payload
    );
  }

  completeDigiLockerPartnerCallback(payload: {
    state: string;
    code?: string;
    error?: string;
    errorDescription?: string;
  }): Observable<ApiResponse<DigiLockerPartnerCallbackResponse>> {
    return this.http.post<ApiResponse<DigiLockerPartnerCallbackResponse>>(
      `${this.apiUrl}/digilocker/partner/callback`,
      payload
    ).pipe(
      tap(res => {
        if (res.success) {
          this.markAadhaarVerifiedInSession();
        }
      })
    );
  }

  markAadhaarVerifiedInSession() {
    const current = this.currentUserSignal();
    if (current) {
      const updated = { ...current, aadhaarVerified: true };
      this.setSession(updated);
    }
  }

  sendAdminLoginOtp(email: string): Observable<ApiResponse<{ email: string; message: string }>> {
    return this.http.post<ApiResponse<{ email: string; message: string }>>(`${this.apiUrl}/admin/send-otp`, { email });
  }

  verifyAdminLoginOtp(email: string, otp: string): Observable<ApiResponse<AuthResponse>> {
    return this.http.post<ApiResponse<AuthResponse>>(`${this.apiUrl}/admin/verify-otp`, { email, otp }).pipe(
      tap(res => {
        if (res.success && res.data) {
          this.setSession(res.data);
        }
      })
    );
  }

  login(email: string, password: string): Observable<ApiResponse<AuthResponse>> {
    return this.http.post<ApiResponse<AuthResponse>>(`${this.apiUrl}/login`, { email, password }).pipe(
      tap(res => {
        if (res.success && res.data) {
          this.setSession(res.data);
        }
      })
    );
  }

  private setSession(authData: AuthResponse) {
    localStorage.setItem('vms_jwt_token', authData.token);
    localStorage.setItem('vms_user_info', JSON.stringify(authData));
    this.currentUserSignal.set(authData);
  }

  logout() {
    localStorage.removeItem('vms_jwt_token');
    localStorage.removeItem('vms_user_info');
    this.currentUserSignal.set(null);
  }
}
