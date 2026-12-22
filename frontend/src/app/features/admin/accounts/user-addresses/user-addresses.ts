import { Component, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { catchError, of } from 'rxjs';
import { UserAddressItem } from '../../../../core/models';
import { AccountsService } from '../../../../core/services/accounts.service/accounts.service';

@Component({
  selector: 'app-user-addresses',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './user-addresses.html',
  styleUrl: './user-addresses.scss',
})
export class UserAddresses {
  private readonly accountsService = inject(AccountsService);

  readonly userId = input<number | null>(null);
  readonly role = input<string | undefined>(undefined);
  readonly addressesUpdated = output<UserAddressItem[]>();

  readonly addresses = signal<UserAddressItem[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly deletingId = signal<number | null>(null);
  readonly errorMessage = signal<string | null>(null);

  readonly popupOpen = signal(false);
  readonly editingAddress = signal<UserAddressItem | null>(null);
  readonly formError = signal<string | null>(null);

  readonly editAddressName = signal('');
  readonly editDetailAddress = signal('');
  readonly editWard = signal('');
  readonly editDistrict = signal('');
  readonly editProvince = signal('');
  readonly editIsDefault = signal(false);

  constructor() {
    effect(() => {
      const targetUserId = this.userId();
      this.errorMessage.set(null);
      this.formError.set(null);
      this.popupOpen.set(false);
      this.editingAddress.set(null);

      if (!targetUserId) {
        this.addresses.set([]);
        this.loading.set(false);
        return;
      }

      this.loadAddresses(targetUserId);
    });
  }

  private loadAddresses(targetUserId: number): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.accountsService
      .getUserAddresses(targetUserId)
      .pipe(catchError(() => of([] as UserAddressItem[])))
      .subscribe({
        next: (list) => {
          this.addresses.set(list);
          this.loading.set(false);
          this.addressesUpdated.emit(list);
        },
        error: (err: unknown) => {
          this.addresses.set([]);
          this.loading.set(false);
          this.errorMessage.set(
            err instanceof Error ? err.message : 'Không thể tải danh sách địa chỉ.'
          );
        },
      });
  }

  formatArea(addr: UserAddressItem): string {
    return [addr.ward, addr.district, addr.province].filter((part) => !!part).join(', ') || '—';
  }

  openAddPopup(): void {
    this.formError.set(null);
    this.editingAddress.set(null);
    this.editAddressName.set('');
    this.editDetailAddress.set('');
    this.editWard.set('');
    this.editDistrict.set('');
    this.editProvince.set('');
    this.editIsDefault.set(this.addresses().length === 0);
    this.popupOpen.set(true);
  }

  openEditPopup(addr: UserAddressItem): void {
    this.formError.set(null);
    this.editingAddress.set(addr);
    this.editAddressName.set(addr.address_name ?? '');
    this.editDetailAddress.set(addr.detail_address ?? '');
    this.editWard.set(addr.ward ?? '');
    this.editDistrict.set(addr.district ?? '');
    this.editProvince.set(addr.province ?? '');
    this.editIsDefault.set(Boolean(addr.is_default));
    this.popupOpen.set(true);
  }

  closePopup(): void {
    this.formError.set(null);
    this.popupOpen.set(false);
    this.editingAddress.set(null);
  }

  saveAddress(): void {
    const targetUserId = this.userId();
    if (!targetUserId) return;

    const detailAddress = this.editDetailAddress().trim();
    const province = this.editProvince().trim();
    if (!detailAddress || !province) {
      this.formError.set('Vui lòng nhập đầy đủ Địa chỉ chi tiết và Tỉnh/Thành phố.');
      return;
    }

    this.formError.set(null);
    this.saving.set(true);

    const payload: Partial<UserAddressItem> = {
      address_name: this.editAddressName().trim() || null,
      detail_address: detailAddress,
      ward: this.editWard().trim() || null,
      district: this.editDistrict().trim() || null,
      province,
      is_default: this.editIsDefault(),
    };

    const current = this.editingAddress();
    const request$ = current
      ? this.accountsService.updateUserAddress(targetUserId, current.id, payload, this.role())
      : this.accountsService.addUserAddress(targetUserId, payload, this.role());

    request$.subscribe({
      next: () => {
        this.saving.set(false);
        this.closePopup();
        this.loadAddresses(targetUserId);
      },
      error: (err: unknown) => {
        this.saving.set(false);
        this.formError.set(
          err instanceof Error
            ? err.message
            : current
              ? 'Cập nhật địa chỉ thất bại.'
              : 'Thêm địa chỉ thất bại.'
        );
      },
    });
  }

  deleteAddress(addr: UserAddressItem): void {
    const targetUserId = this.userId();
    if (!targetUserId) return;

    const label = addr.address_name || addr.detail_address || `#${addr.id}`;
    if (!window.confirm(`Xác nhận xoá địa chỉ "${label}"?`)) {
      return;
    }

    this.errorMessage.set(null);
    this.deletingId.set(addr.id);

    this.accountsService.deleteUserAddress(targetUserId, addr.id).subscribe({
      next: () => {
        this.deletingId.set(null);
        if (this.editingAddress()?.id === addr.id) {
          this.closePopup();
        }
        this.loadAddresses(targetUserId);
      },
      error: (err: unknown) => {
        this.deletingId.set(null);
        this.errorMessage.set(
          err instanceof Error ? err.message : 'Xoá địa chỉ thất bại.'
        );
      },
    });
  }
}