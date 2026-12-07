import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { BankService, errorMessage } from '../../core/bank.service';
import { Beneficiary, BeneficiaryRequest } from '../../core/models';

@Component({
  selector: 'app-beneficiaries',
  imports: [FormsModule],
  templateUrl: './beneficiaries.html'
})
export class BeneficiariesPage implements OnInit {
  private bank = inject(BankService);

  beneficiaries = signal<Beneficiary[]>([]);
  loading = signal(false);
  error = signal('');
  success = signal('');
  keyword = '';

  form: BeneficiaryRequest = this.emptyForm();

  physiques = computed(() => this.beneficiaries().filter(b => b.type === 'PHYSIQUE').length);
  morales = computed(() => this.beneficiaries().filter(b => b.type === 'MORALE').length);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.bank.getBeneficiaries(this.keyword).subscribe({
      next: data => { this.beneficiaries.set(data); this.loading.set(false); },
      error: err => { this.error.set(errorMessage(err)); this.loading.set(false); }
    });
  }

  save(): void {
    this.clear();
    if (this.form.type === 'MORALE') this.form.prenom = '';
    this.bank.createBeneficiary(this.form).subscribe({
      next: () => {
        this.success.set(`Bénéficiaire « ${this.form.nom} » ajouté avec succès.`);
        this.form = this.emptyForm();
        setTimeout(() => this.load(), 500); // projection asynchrone (CQRS)
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  remove(b: Beneficiary): void {
    if (!confirm(`Supprimer le bénéficiaire ${b.nom} ${b.prenom ?? ''} ?`)) return;
    this.clear();
    this.bank.deleteBeneficiary(b.id).subscribe({
      next: () => { this.success.set('Bénéficiaire supprimé.'); setTimeout(() => this.load(), 500); },
      error: err => this.error.set(errorMessage(err))
    });
  }

  initials(b: Beneficiary): string {
    return ((b.nom?.[0] ?? '') + (b.prenom?.[0] ?? b.nom?.[1] ?? '')).toUpperCase();
  }

  formatRib(rib: string): string {
    return rib?.replace(/(\d{3})(\d{3})(\d{16})(\d{2})/, '$1 $2 $3 $4') ?? '';
  }

  private clear(): void {
    this.error.set('');
    this.success.set('');
  }

  private emptyForm(): BeneficiaryRequest {
    return { nom: '', prenom: '', rib: '', type: 'PHYSIQUE' };
  }
}
