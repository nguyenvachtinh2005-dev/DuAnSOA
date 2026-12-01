import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  Subject,
  Subscription,
  catchError,
  debounceTime,
  distinctUntilChanged,
  forkJoin,
  map,
  of,
  switchMap,
} from 'rxjs';
import {
  AccountOverviewItem,
  AccountRole,
} from '../../../../core/models/account-management.model';
import { CaregiverCertificate } from '../../../../core/models';
import { AccountStatus } from '../../../../core/models/auth.model';
import { AccountsService } from '../../../../core/services/accounts.service/accounts.service';
import { AccountModeSelector } from '../account-mode-selector/account-mode-selector';
import { CustomerAccounts } from '../customer-accounts/customer-accounts';
import { CaregiverAccounts } from '../caregiver-accounts/caregiver-accounts';

type CertificateWithExpiry = CaregiverCertificate & {
  expires_at?: string | null;
  expired_at?: string | null;
  expiry_date?: string | null;
};

@Component({
  selector: 'app-account-list',
  standalone: true,
  imports: [CommonModule, FormsModule, AccountModeSelector, CustomerAccounts, CaregiverAccounts],
  templateUrl: './account-list.html',
  styleUrl: './account-list.scss',
})
export class AccountList implements OnInit, OnDestroy {
  private readonly accountsService = inject(AccountsService);
  private readonly searchSubject = new Subject<string>();
  private searchSub?: Subscription;
  private loadSub?: Subscription;
  private pendingFlagsSub?: Subscription;

  readonly activeRole = signal<AccountRole | null>(null);
  readonly searchQuery = signal('');
  readonly statusFilter = signal<AccountStatus | 'ALL'>('ALL');
  readonly accounts = signal<AccountOverviewItem[]>([]);
  readonly loading = signal(false);

  readonly selectedCustomer = signal<AccountOverviewItem | null>(null);
  readonly selectedCaregiver = signal<AccountOverviewItem | null>(null);
  readonly pendingDocCaregiverIds = signal<Set<number>>(new Set());
  readonly errorMessage = signal<string | null>(null);

  ngOnInit(): void {
    this.searchSub = this.searchSubject
      .pipe(debounceTime(300), distinctUntilChanged())
      .subscribe((term) => {
        this.searchQuery.set(term);
        this.loadAccounts();
      });
  }

  ngOnDestroy(): void {
    this.searchSub?.unsubscribe();
    this.loadSub?.unsubscribe();
    this.pendingFlagsSub?.unsubscribe();
  }

  onSelectRole(role: AccountRole): void {
    this.pendingFlagsSub?.unsubscribe();
    this.pendingDocCaregiverIds.set(new Set());
    this.activeRole.set(role);
    this.selectedCustomer.set(null);
    this.selectedCaregiver.set(null);
    this.searchQuery.set('');
    this.statusFilter.set('ALL');
    this.loadAccounts();
  }

  backToSelector(): void {
    this.loadSub?.unsubscribe();
    this.pendingFlagsSub?.unsubscribe();
    this.pendingDocCaregiverIds.set(new Set());
    this.activeRole.set(null);
    this.accounts.set([]);
    this.selectedCustomer.set(null);
    this.selectedCaregiver.set(null);
    this.errorMessage.set(null);
    this.loading.set(false);
  }

  onSearchInput(value: string): void {
    this.searchSubject.next(value);
  }

  onStatusFilterChange(value: AccountStatus | 'ALL'): void {
    this.statusFilter.set(value);
    this.loadAccounts();
  }

  loadAccounts(): void {
    const role = this.activeRole();
    if (!role) return;

    this.loadSub?.unsubscribe();
    this.pendingFlagsSub?.unsubscribe();
    this.loading.set(true);
    this.errorMessage.set(null);

    this.loadSub = this.accountsService
      .getAccountsByRole({
        role,
        status: this.statusFilter(),
      })
      .pipe(
        switchMap((authList) => {
          if (!authList.length) {
            return of([] as AccountOverviewItem[]);
          }

          const profileCalls = authList.map((acc) =>
            this.accountsService.getUserProfileById(acc.id).pipe(
              catchError(() => of(null))
            )
          );

          return forkJoin(profileCalls).pipe(
            map((profiles) =>
              authList.map((acc, idx) => {
                const profile = profiles[idx];
                return {
                  id: acc.id,
                  email: acc.email,
                  role: acc.role,
                  account_status: acc.account_status,
                  email_verified: acc.email_verified ?? false,
                  last_login_at: acc.last_login_at ?? null,
                  created_at: acc.created_at ?? '',
                  full_name: profile?.full_name ?? acc.email,
                  phone: profile?.phone ?? null,
                  date_of_birth: profile?.date_of_birth ?? null,
                  gender: profile?.gender ?? null,
                  avatar_url: profile?.avatar_url ?? null,
                } as AccountOverviewItem;
              })
            )
          );
        }),
        map((merged) => {
          const keyword = this.searchQuery().trim().toLowerCase();
          if (!keyword) return merged;

          return merged.filter(
            (item) =>
              item.full_name.toLowerCase().includes(keyword) ||
              item.email.toLowerCase().includes(keyword) ||
              (item.phone ?? '').toLowerCase().includes(keyword)
          );
        })
      )
      .subscribe({
        next: (list) => {
          this.accounts.set(list);
          this.loading.set(false);
          if (role === 'CAREGIVER') {
            this.refreshCaregiverPendingFlags(list);
          } else {
            this.pendingDocCaregiverIds.set(new Set());
          }
        },
        error: (err: unknown) => {
          this.accounts.set([]);
          this.loading.set(false);
          this.errorMessage.set(
            err instanceof Error ? err.message : 'Không thể tải danh sách tài khoản.'
          );
        },
      });
  }

  hasPendingDocument(accountId: number): boolean {
    return this.activeRole() === 'CAREGIVER' && this.pendingDocCaregiverIds().has(accountId);
  }

  openProfile(item: AccountOverviewItem): void {
    if (this.activeRole() === 'CUSTOMER') {
      this.selectedCustomer.set(item);
      this.selectedCaregiver.set(null);
    } else if (this.activeRole() === 'CAREGIVER') {
      this.selectedCaregiver.set(item);
      this.selectedCustomer.set(null);
    }
  }

  onAccountUpdated(updated: AccountOverviewItem): void {
    this.accounts.update((rows) => rows.map((r) => (r.id === updated.id ? updated : r)));
    if (this.selectedCustomer()?.id === updated.id) {
      this.selectedCustomer.set(updated);
    }
    if (this.selectedCaregiver()?.id === updated.id) {
      this.selectedCaregiver.set(updated);
    }
  }

  onAccountRemoved(accountId: number): void {
    this.accounts.update((rows) => rows.filter((r) => r.id !== accountId));
    this.pendingDocCaregiverIds.update((set) => {
      const next = new Set(set);
      next.delete(accountId);
      return next;
    });
    if (this.selectedCustomer()?.id === accountId) {
      this.selectedCustomer.set(null);
    }
    if (this.selectedCaregiver()?.id === accountId) {
      this.selectedCaregiver.set(null);
    }
  }

  onCaregiverPendingChanged(event: { caregiverId: number; hasPending: boolean }): void {
    this.pendingDocCaregiverIds.update((set) => {
      const next = new Set(set);
      if (event.hasPending) {
        next.add(event.caregiverId);
      } else {
        next.delete(event.caregiverId);
      }
      return next;
    });
  }

  private isPendingReviewDoc(doc: CertificateWithExpiry): boolean {
    if (doc.verification_status !== 'PENDING') {
      return false;
    }

    const rawExpiry = doc.expires_at ?? doc.expired_at ?? doc.expiry_date ?? null;
    if (rawExpiry) {
      const expiryTime = Date.parse(rawExpiry);
      if (!Number.isNaN(expiryTime) && expiryTime < Date.now()) {
        return false;
      }
    }

    return true;
  }

  private refreshCaregiverPendingFlags(list: AccountOverviewItem[]): void {
    this.pendingFlagsSub?.unsubscribe();

    if (this.activeRole() !== 'CAREGIVER' || list.length === 0) {
      this.pendingDocCaregiverIds.set(new Set());
      return;
    }

    const checks = list.map((item) =>
      this.accountsService
        .getCaregiverProfile(item.id)
        .pipe(
          switchMap((profile) =>
            profile?.id
              ? this.accountsService.getCaregiverDocuments(profile.id)
              : of([])
          ),
          catchError(() => of([]))
        )
        .pipe(
          map((docs) => ({
            accountId: item.id,
            hasPending: docs.some((d) => this.isPendingReviewDoc(d)),
          }))
        )
    );

    this.pendingFlagsSub = forkJoin(checks).subscribe({
      next: (results) => {
        if (this.activeRole() !== 'CAREGIVER') return;
        const nextPending = new Set<number>();
        for (const r of results) {
          if (r.hasPending) {
            nextPending.add(r.accountId);
          }
        }
        this.pendingDocCaregiverIds.set(nextPending);
      },
      error: () => {
        if (this.activeRole() !== 'CAREGIVER') return;
        this.pendingDocCaregiverIds.set(new Set());
      },
    });
  }
}