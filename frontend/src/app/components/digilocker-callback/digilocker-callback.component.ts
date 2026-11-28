import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-digilocker-callback',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="callback-page">
      <div class="callback-card card-modern">
        <div class="spinner-box" *ngIf="!errorMsg">
          <i class="ri-loader-4-line ri-spin dl-spin"></i>
          <h2>Completing DigiLocker e-KYC Verification...</h2>
          <p>Validating OAuth 2.0 token &amp; fetching verified Aadhaar credentials via DigiLocker Partner API.</p>
        </div>

        <div class="error-box" *ngIf="errorMsg">
          <i class="ri-error-warning-line dl-err"></i>
          <h2>DigiLocker Verification Incomplete</h2>
          <p>{{ errorMsg }}</p>
          <button class="btn btn-primary" (click)="returnToRegistration()">Return to Registration</button>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .callback-page {
      min-height: calc(100vh - 65px);
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 24px;
      background-color: var(--bg-main);
    }
    .callback-card {
      max-width: 480px;
      width: 100%;
      padding: 40px 28px;
      text-align: center;
    }
    .dl-spin {
      font-size: 44px;
      color: var(--olive-700);
      display: inline-block;
      margin-bottom: 16px;
    }
    .dl-err {
      font-size: 44px;
      color: var(--danger);
      display: inline-block;
      margin-bottom: 16px;
    }
    h2 {
      font-size: 20px;
      margin-bottom: 10px;
    }
    p {
      color: var(--text-secondary);
      font-size: 14px;
      margin-bottom: 20px;
    }
  `]
})
export class DigiLockerCallbackComponent implements OnInit {
  errorMsg = '';

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private authService: AuthService
  ) {}

  ngOnInit() {
    this.route.queryParams.subscribe(params => {
      const code = params['code'];
      const state = params['state'];
      const error = params['error'];
      const errorDescription = params['error_description'];

      if (!state) {
        this.errorMsg = 'Invalid DigiLocker callback: missing OAuth state parameter.';
        return;
      }

      if (error) {
        this.authService.completeDigiLockerPartnerCallback({
          state,
          error,
          errorDescription
        }).subscribe({
          next: () => this.redirectWithError(errorDescription || 'DigiLocker verification cancelled.'),
          error: err => this.redirectWithError(err.error?.message || errorDescription || 'DigiLocker verification cancelled.')
        });
        return;
      }

      if (!code) {
        this.redirectWithError('DigiLocker callback did not return an authorization code.');
        return;
      }

      this.authService.completeDigiLockerPartnerCallback({ state, code }).subscribe({
        next: res => {
          const passCode = res.data?.passCode || '';
          this.router.navigate(['/register'], {
            queryParams: { kyc: 'verified', passCode },
            replaceUrl: true
          });
        },
        error: err => {
          this.redirectWithError(err.error?.message || 'Failed to complete DigiLocker Partner verification.');
        }
      });
    });
  }

  private redirectWithError(message: string) {
    this.router.navigate(['/register'], {
      queryParams: { kycError: message },
      replaceUrl: true
    });
  }

  returnToRegistration() {
    this.router.navigate(['/register'], {
      queryParams: { kycError: this.errorMsg || 'DigiLocker verification interrupted.' },
      replaceUrl: true
    });
  }
}
