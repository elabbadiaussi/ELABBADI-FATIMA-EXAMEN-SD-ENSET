import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe, DecimalPipe } from '@angular/common';
import { BankService, errorMessage } from '../../core/bank.service';
import { Beneficiary, Transfer, TransferRequest, TransferStatus } from '../../core/models';

@Component({
  selector: 'app-transfers',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './transfers.html'
})
export class TransfersPage implements OnInit {
  private bank = inject(BankService);

  transfers = signal<Transfer[]>([]);
  beneficiaries = signal<Beneficiary[]>([]);
  error = signal('');
  success = signal('');
  statusFilter: TransferStatus | '' = '';
  statuses: TransferStatus[] = ['PENDING', 'EXECUTED', 'REJECTED', 'CANCELED'];
  labels: Record<TransferStatus, string> = {
    PENDING: 'En attente', EXECUTED: 'Exécuté', REJECTED: 'Rejeté', CANCELED: 'Annulé'
  };

  form: TransferRequest = this.emptyForm();

  beneficiaryNames = computed(() => {
    const map = new Map<string, string>();
    this.beneficiaries().forEach(b => map.set(b.id, `${b.nom} ${b.prenom ?? ''}`.trim()));
    return map;
  });

  count = (s: TransferStatus) => this.transfers().filter(t => t.status === s).length;
  executedTotal = computed(() => this.transfers().filter(t => t.status === 'EXECUTED')
    .reduce((sum, t) => sum + Number(t.amount), 0));

  ngOnInit(): void {
    this.bank.getBeneficiaries().subscribe({
      next: b => this.beneficiaries.set(b),
      error: err => this.error.set(errorMessage(err))
    });
    this.load();
  }

  load(): void {
    this.bank.getTransfers(this.statusFilter).subscribe({
      next: data => this.transfers.set([...data].sort((a, b) => (b.date ?? '').localeCompare(a.date ?? ''))),
      error: err => this.error.set(errorMessage(err))
    });
  }

  save(): void {
    this.clear();
    this.bank.createTransfer(this.form).subscribe({
      next: () => {
        this.success.set(`Virement de ${this.form.amount} DH enregistré.`);
        this.form = this.emptyForm();
        setTimeout(() => this.load(), 500);
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  change(t: Transfer, action: 'execute' | 'reject' | 'cancel'): void {
    this.clear();
    let reason = '';
    if (action === 'reject') {
      const r = prompt('Motif du rejet :');
      if (r === null) return;
      reason = r;
    }
    const done = { execute: 'exécuté', reject: 'rejeté', cancel: 'annulé' }[action];
    this.bank.changeStatus(t.id, action, reason).subscribe({
      next: () => { this.success.set(`Virement ${done}.`); setTimeout(() => this.load(), 500); },
      error: err => this.error.set(errorMessage(err))
    });
  }

  badge(status: TransferStatus): string {
    return { PENDING: 'soft-warning', EXECUTED: 'soft-success', REJECTED: 'soft-danger', CANCELED: 'soft-secondary' }[status];
  }

  private clear(): void {
    this.error.set('');
    this.success.set('');
  }

  private emptyForm(): TransferRequest {
    return { beneficiaryId: '', sourceRib: '', amount: null, description: '', type: 'NORMAL' };
  }
}
