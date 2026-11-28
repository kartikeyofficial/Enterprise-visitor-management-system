import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-digilocker-platform',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="dl-gateway-shell">
      <div class="dl-gateway-card">
        <div class="dl-top-strip">
          <div class="dl-brand">
            <div class="dl-emblem"><i class="ri-government-line"></i></div>
            <div>
              <div class="dl-title">DigiLocker &bull; MeriPehchaan</div>
              <div class="dl-subtitle">Ministry of Electronics &amp; IT, Government of India</div>
            </div>
          </div>
          <span class="dl-env-badge">PARTNER SANDBOX OAUTH 2.0</span>
        </div>

        <div class="dl-requester-bar">
          <div class="req-info">
            <span class="req-label">Partner Application</span>
            <strong>{{ clientId }}</strong>
          </div>
          <div class="req-info text-right">
            <span class="req-label">Partner API Key</span>
            <code>{{ partnerKeyId }}</code>
          </div>
        </div>

        <div *ngIf="errorMsg" class="dl-error-banner">
          <i class="ri-error-warning-line"></i>
          <span>{{ errorMsg }}</span>
        </div>

        <div class="dl-body">
          <h2>Sign in to DigiLocker &amp; Grant e-KYC Consent</h2>
          <p class="dl-desc">
            You are authenticating on the dedicated DigiLocker Partner Platform. Your Aadhaar credentials are processed
            strictly inside DigiLocker and never shared with the host website.
          </p>

          <div class="dl-scope-box">
            <div class="scope-header">
              <i class="ri-shield-check-fill"></i>
              <span>Requested Partner Consent Scope: <strong>{{ scope }}</strong></span>
            </div>
            <ul>
              <li>Verified e-Aadhaar XML (Name, Date of Birth, Gender &amp; Address)</li>
              <li>Masked Aadhaar Reference (Last 4 digits only)</li>
            </ul>
          </div>

          <div class="dl-form-grid">
            <div class="form-group">
              <label for="dl-user-id">DigiLocker Aadhaar / Mobile Number</label>
              <input
                id="dl-user-id"
                type="text"
                [(ngModel)]="aadhaarInput"
                maxlength="14"
                placeholder="Enter 12-digit Aadhaar or Mobile (e.g. 5432 9876 4321)"
                class="dl-input"
                [disabled]="loading"
              />
            </div>

            <div class="form-group">
              <label for="dl-sec-pin">6-Digit DigiLocker Security PIN</label>
              <input
                id="dl-sec-pin"
                type="password"
                [(ngModel)]="securityPin"
                maxlength="6"
                placeholder="Enter 6-digit Security PIN"
                class="dl-input"
                [disabled]="loading"
              />
            </div>
          </div>

          <div class="dl-consent-note">
            <i class="ri-lock-2-line"></i>
            <span>Session ID: <strong>{{ sessionId }}</strong> &bull; Protected by OAuth 2.0 PKCE (S256)</span>
          </div>

          <div class="dl-actions">
            <button
              class="dl-btn-allow"
              [disabled]="loading || !isInputValid()"
              (click)="authorizeConsent(true)"
            >
              <i *ngIf="loading" class="ri-loader-4-line ri-spin"></i>
              <i *ngIf="!loading" class="ri-checkbox-circle-fill"></i>
              <span>{{ loading ? 'Authorizing with UIDAI...' : 'Allow & Complete Aadhaar KYC' }}</span>
            </button>

            <button
              class="dl-btn-deny"
              [disabled]="loading"
              (click)="authorizeConsent(false)"
            >
              Deny &amp; Return
            </button>
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .dl-gateway-shell {
      min-height: calc(100vh - 65px);
      background: linear-gradient(160deg, #eef4fb 0%, #f8fafc 100%);
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 32px 16px;
    }
    .dl-gateway-card {
      width: 100%;
      max-width: 560px;
      background: #ffffff;
      border: 1px solid #d5e2f0;
      border-radius: 16px;
      box-shadow: 0 20px 50px rgba(14, 58, 108, 0.12);
      overflow: hidden;
    }
    .dl-top-strip {
      background: linear-gradient(135deg, #0c3d75 0%, #145da0 100%);
      color: #ffffff;
      padding: 18px 24px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      flex-wrap: wrap;
    }
    .dl-brand {
      display: flex;
      align-items: center;
      gap: 12px;
    }
    .dl-emblem {
      width: 40px;
      height: 40px;
      border-radius: 10px;
      background: rgba(255, 255, 255, 0.16);
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 22px;
    }
    .dl-title {
      font-weight: 800;
      font-size: 16px;
      letter-spacing: 0.01em;
    }
    .dl-subtitle {
      font-size: 11.5px;
      opacity: 0.86;
    }
    .dl-env-badge {
      font-size: 10.5px;
      font-weight: 700;
      letter-spacing: 0.05em;
      background: rgba(255, 255, 255, 0.18);
      border: 1px solid rgba(255, 255, 255, 0.35);
      padding: 4px 10px;
      border-radius: 999px;
    }
    .dl-requester-bar {
      background: #f4f8fc;
      border-bottom: 1px solid #e2ecf5;
      padding: 12px 24px;
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 12.5px;
      color: #243b53;
    }
    .req-info {
      display: flex;
      flex-direction: column;
      gap: 2px;
    }
    .req-label {
      font-size: 11px;
      color: #627d98;
      text-transform: uppercase;
      font-weight: 600;
    }
    .dl-body {
      padding: 26px 24px 28px;
    }
    .dl-body h2 {
      font-size: 20px;
      color: #102a43;
      margin: 0 0 8px;
    }
    .dl-desc {
      font-size: 13.5px;
      color: #486581;
      line-height: 1.5;
      margin-bottom: 18px;
    }
    .dl-scope-box {
      background: #f0f9f4;
      border: 1px solid #bde5cb;
      border-radius: 10px;
      padding: 12px 16px;
      margin-bottom: 20px;
      color: #1b4332;
      font-size: 13px;
    }
    .scope-header {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 6px;
    }
    .dl-scope-box ul {
      margin: 0;
      padding-left: 22px;
      font-size: 12.5px;
      color: #2d6a4f;
    }
    .dl-form-grid {
      display: flex;
      flex-direction: column;
      gap: 14px;
      margin-bottom: 16px;
    }
    .form-group label {
      display: block;
      font-size: 12.5px;
      font-weight: 600;
      color: #243b53;
      margin-bottom: 6px;
    }
    .dl-input {
      width: 100%;
      padding: 11px 14px;
      border: 1px solid #bcccdc;
      border-radius: 8px;
      font-size: 14px;
      box-sizing: border-box;
    }
    .dl-input:focus {
      outline: none;
      border-color: #145da0;
      box-shadow: 0 0 0 3px rgba(20, 93, 160, 0.14);
    }
    .dl-consent-note {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 12px;
      color: #627d98;
      margin-bottom: 20px;
    }
    .dl-actions {
      display: flex;
      gap: 12px;
    }
    .dl-btn-allow {
      flex: 1;
      background: #145da0;
      color: #ffffff;
      border: none;
      border-radius: 8px;
      padding: 12px 18px;
      font-size: 14px;
      font-weight: 700;
      cursor: pointer;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 8px;
    }
    .dl-btn-allow:hover:not(:disabled) {
      background: #0c4478;
    }
    .dl-btn-allow:disabled {
      opacity: 0.6;
      cursor: not-allowed;
    }
    .dl-btn-deny {
      background: #f1f5f9;
      color: #334155;
      border: 1px solid #cbd5e1;
      border-radius: 8px;
      padding: 12px 16px;
      font-size: 13.5px;
      font-weight: 600;
      cursor: pointer;
    }
    .dl-error-banner {
      background: #fef2f2;
      color: #b91c1c;
      padding: 12px 24px;
      font-size: 13px;
      display: flex;
      align-items: center;
      gap: 8px;
      border-bottom: 1px solid #fecaca;
    }
    .text-right {
      text-align: right;
    }
  `]
})
export class DigiLockerPlatformComponent implements OnInit {
  state = '';
  sessionId = '';
  clientId = 'ENTERPRISE_VMS_PARTNER';
  partnerKeyId = '****';
  scope = 'eaadhaar';

  aadhaarInput = '';
  securityPin = '';
  loading = false;
  errorMsg = '';

  constructor(
    private route: ActivatedRoute,
    private authService: AuthService
  ) {}

  ngOnInit() {
    this.route.queryParams.subscribe(params => {
      this.state = params['state'] || '';
      this.sessionId = params['session_id'] || '';
      this.clientId = params['client_id'] || 'ENTERPRISE_VMS_PARTNER';
      this.partnerKeyId = params['partner_key_id'] || '****';
      this.scope = params['scope'] || 'eaadhaar';

      if (!this.state) {
        this.errorMsg = 'Missing OAuth 2.0 state parameter from requesting partner application.';
      }
    });
  }

  isInputValid(): boolean {
    const digits = this.aadhaarInput.replace(/[^0-9]/g, '');
    return digits.length >= 10 && this.securityPin.trim().length >= 4 && !!this.state;
  }

  authorizeConsent(consentGranted: boolean) {
    if (!this.state) return;
    this.loading = true;
    this.errorMsg = '';

    const digits = this.aadhaarInput.replace(/[^0-9]/g, '');
    const last4 = digits.length >= 4 ? digits.slice(-4) : '4321';

    let visitorName = '';
    try {
      const pendingRaw = sessionStorage.getItem('vms_dl_pending');
      if (pendingRaw) {
        const pending = JSON.parse(pendingRaw);
        visitorName = [pending.firstName, pending.lastName].filter(Boolean).join(' ').trim();
      }
    } catch {}

    this.authService.authorizeDigiLockerSandboxPlatform({
      state: this.state,
      sessionId: this.sessionId,
      consentGranted,
      aadhaarLast4: last4,
      fullName: visitorName
    }).subscribe({
      next: res => {
        this.loading = false;
        if (res.data?.redirectUrl) {
          window.location.href = res.data.redirectUrl;
        }
      },
      error: err => {
        this.loading = false;
        this.errorMsg = err.error?.message || 'DigiLocker authorization failed. Session may have expired.';
      }
    });
  }
}
