import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ApiResponse, AuditLog, CheckInRecord, DashboardStats, HostDto, HostRequest, ScanResultResponse, VisitorPassDto } from '../models/models';

@Injectable({
  providedIn: 'root'
})
export class AdminService {
  private adminApiUrl = `${environment.apiUrl}/admin`;
  private hostApiUrl = `${environment.apiUrl}/host`;

  constructor(private http: HttpClient) {}

  scanQr(qrPayload: string, terminalLocation = 'Main Reception Gate', notes = ''): Observable<ApiResponse<ScanResultResponse>> {
    return this.http.post<ApiResponse<ScanResultResponse>>(`${this.adminApiUrl}/scan`, {
      qrPayload,
      terminalLocation,
      notes
    });
  }

  getDashboardStats(): Observable<ApiResponse<DashboardStats>> {
    return this.http.get<ApiResponse<DashboardStats>>(`${this.adminApiUrl}/stats`);
  }

  getAllPasses(): Observable<ApiResponse<VisitorPassDto[]>> {
    return this.http.get<ApiResponse<VisitorPassDto[]>>(`${this.adminApiUrl}/passes`);
  }

  getCheckInHistory(): Observable<ApiResponse<CheckInRecord[]>> {
    return this.http.get<ApiResponse<CheckInRecord[]>>(`${this.adminApiUrl}/check-in-history`);
  }

  getAuditLogs(): Observable<ApiResponse<AuditLog[]>> {
    return this.http.get<ApiResponse<AuditLog[]>>(`${this.adminApiUrl}/audit-logs`);
  }

  updatePassStatus(passId: number, status: string, remarks = ''): Observable<ApiResponse<VisitorPassDto>> {
    return this.http.post<ApiResponse<VisitorPassDto>>(`${this.adminApiUrl}/pass-decision`, {
      passId,
      status,
      remarks
    });
  }

  getPendingHostApprovals(): Observable<ApiResponse<VisitorPassDto[]>> {
    return this.http.get<ApiResponse<VisitorPassDto[]>>(`${this.hostApiUrl}/pending-approvals`);
  }

  makeHostDecision(passId: number, status: string, remarks = ''): Observable<ApiResponse<VisitorPassDto>> {
    return this.http.post<ApiResponse<VisitorPassDto>>(`${this.hostApiUrl}/decision`, {
      passId,
      status,
      remarks
    });
  }

  // ==============================================================
  // ENTERPRISE HOST MANAGEMENT (CRUD)
  // ==============================================================

  getAllHosts(): Observable<ApiResponse<HostDto[]>> {
    return this.http.get<ApiResponse<HostDto[]>>(`${this.adminApiUrl}/hosts`);
  }

  createHost(data: HostRequest): Observable<ApiResponse<HostDto>> {
    return this.http.post<ApiResponse<HostDto>>(`${this.adminApiUrl}/hosts`, data);
  }

  updateHost(id: number, data: HostRequest): Observable<ApiResponse<HostDto>> {
    return this.http.put<ApiResponse<HostDto>>(`${this.adminApiUrl}/hosts/${id}`, data);
  }

  deleteHost(id: number): Observable<ApiResponse<string>> {
    return this.http.delete<ApiResponse<string>>(`${this.adminApiUrl}/hosts/${id}`);
  }
}
