import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  template: `
    <div class="login-page">
      <div class="login-card card-modern fade-in">

        <div class="login-header text-center">
          <div class="brand-badge">
            <i class="ri-shield-keyhole-fill"></i>
          </div>
          <h2>Admin Reception Sign In</h2>
          <p class="text-secondary">Enter your administrator email to receive a 6-digit login OTP. No password required.</p>
        </div>

        <div *ngIf="errorMessage" class="alert-box alert-error">
          <i class="ri-error-warning-line"></i>
          <span>{{ errorMessage }}</span>
        </div>

        <div *ngIf="statusMessage && !errorMessage" class="alert-box alert-success">
          <i class="ri-mail-check-line"></i>
          <span>{{ statusMessage }}</span>
        </div>

        <!-- Step 1: Enter Admin Email & Request OTP -->
        <form *ngIf="!otpSent" (ngSubmit)="requestOtp()">
          <div class="form-group">
            <label class="form-label" for="login-email">Administrator Email Address</label>
            <div class="input-with-icon">
              <i class="ri-mail-line input-icon"></i>
              <input
                id="login-email"
                type="email"
                [(ngModel)]="email"
                name="email"
                placeholder="name@enterprise.com"
                class="form-input"
                [disabled]="loading"
                required
              />
            </div>
          </div>

          <button
            type="submit"
            class="btn btn-primary btn-block"
            [disabled]="loading || !email || !isValidEmail(email)"
          >
            <i *ngIf="loading" class="ri-loader-4-line ri-spin"></i>
            <i *ngIf="!loading" class="ri-send-plane-fill"></i>
            <span>{{ loading ? 'Sending Login OTP...' : 'Send Login OTP' }}</span>
          </button>
        </form>

        <!-- Step 2: Enter 6-Digit Email OTP -->
        <form *ngIf="otpSent" (ngSubmit)="verifyOtp()" class="fade-in">
          <div class="verified-email-chip">
            <i class="ri-mail-check-line"></i>
            <span>OTP sent to <strong>{{ email }}</strong></span>
            <button type="button" class="btn-link" [disabled]="loading" (click)="changeEmail()">Change</button>
          </div>

          <div class="form-group">
            <label class="form-label" for="admin-otp">Enter 6-Digit Login OTP</label>
            <input
              id="admin-otp"
              type="text"
              maxlength="6"
              [(ngModel)]="otpCode"
              name="otpCode"
              placeholder="Enter 6-digit OTP"
              class="form-input otp-input-field"
              [disabled]="loading"
              required
            />
          </div>

          <button
            type="submit"
            class="btn btn-primary btn-block"
            [disabled]="loading || !otpCode || otpCode.trim().length !== 6"
          >
            <i *ngIf="loading" class="ri-loader-4-line ri-spin"></i>
            <i *ngIf="!loading" class="ri-shield-check-line"></i>
            <span>{{ loading ? 'Verifying OTP...' : 'Verify OTP & Sign In' }}</span>
          </button>

          <button
            type="button"
            class="btn btn-secondary btn-block"
            [disabled]="loading"
            (click)="requestOtp()"
          >
            <i class="ri-refresh-line"></i> Resend OTP
          </button>
        </form>

        <div class="login-footer text-center">
          <span>New visitor?</span>
          <a routerLink="/register" class="link-bold"> Register for a Pass</a>
        </div>

      </div>
    </div>
  `,
  styles: [`
    .login-page {
      min-height: calc(100vh - 65px);
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 30px 20px;
      background-color: var(--bg-main);
    }
    .login-card {
      max-width: 460px;
      width: 100%;
      padding: 36px 32px;
    }
    .login-header {
      margin-bottom: 24px;
    }
    .brand-badge {
      width: 52px;
      height: 52px;
      border-radius: 14px;
      background: linear-gradient(135deg, var(--olive-700), var(--olive-900));
      color: #FFFFFF;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      font-size: 26px;
      margin-bottom: 14px;
      box-shadow: 0 4px 12px rgba(44, 58, 37, 0.2);
    }
    .input-with-icon {
      position: relative;
    }
    .input-icon {
      position: absolute;
      left: 14px;
      top: 50%;
      transform: translateY(-50%);
      color: var(--text-muted);
      font-size: 18px;
    }
    .input-with-icon .form-input {
      padding-left: 42px;
    }
    .otp-input-field {
      text-align: center;
      font-size: 22px;
      letter-spacing: 8px;
      font-weight: 700;
      color: var(--olive-900);
    }
    .verified-email-chip {
      background: var(--bg-surface-alt);
      padding: 10px 14px;
      border-radius: var(--radius-md);
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 18px;
      font-size: 13.5px;
      color: var(--olive-800);
    }
    .btn-link {
      background: none;
      border: none;
      color: var(--olive-700);
      text-decoration: underline;
      font-weight: 600;
      cursor: pointer;
      margin-left: auto;
    }
    .btn-block {
      width: 100%;
      margin-top: 10px;
    }
    .alert-box {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 12px 14px;
      border-radius: var(--radius-md);
      margin-bottom: 18px;
      font-size: 13.5px;
    }
    .alert-success {
      background: var(--olive-50);
      color: var(--olive-800);
      border: 1px solid var(--olive-200);
    }
    .alert-error {
      background: var(--danger-light);
      color: var(--danger);
      border: 1px solid #FFCDD2;
    }
    .login-footer {
      margin-top: 24px;
      font-size: 13.5px;
      color: var(--text-muted);
    }
    .link-bold {
      font-weight: 700;
      color: var(--olive-700);
    }
  `]
})
export class LoginComponent {
  email = '';
  otpCode = '';
  otpSent = false;
  loading = false;
  errorMessage = '';
  statusMessage = '';

  constructor(private authService: AuthService, private router: Router) {}

  isValidEmail(val: string): boolean {
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(val.trim());
  }

  requestOtp() {
    if (!this.email || !this.isValidEmail(this.email)) return;
    this.loading = true;
    this.errorMessage = '';
    this.statusMessage = '';

    this.authService.sendAdminLoginOtp(this.email.trim()).subscribe({
      next: res => {
        this.loading = false;
        this.otpSent = true;
        this.otpCode = '';
        this.statusMessage = res.message || 'Admin login OTP sent to your email.';
      },
      error: err => {
        this.loading = false;
        this.errorMessage = err.error?.message || 'Unable to send OTP. Ensure this email is registered as an Administrator.';
      }
    });
  }

  changeEmail() {
    this.otpSent = false;
    this.otpCode = '';
    this.errorMessage = '';
    this.statusMessage = '';
  }

  verifyOtp() {
    if (!this.email || !this.otpCode) return;
    this.loading = true;
    this.errorMessage = '';

    this.authService.verifyAdminLoginOtp(this.email.trim(), this.otpCode.trim()).subscribe({
      next: res => {
        this.loading = false;
        if (res.data?.role === 'ROLE_ADMIN' || res.data?.role === 'ROLE_HOST') {
          this.router.navigate(['/admin']);
        } else {
          this.router.navigate(['/']);
        }
      },
      error: err => {
        this.loading = false;
        this.errorMessage = err.error?.message || 'Invalid or expired OTP. Please check your email and try again.';
      }
    });
  }
}
