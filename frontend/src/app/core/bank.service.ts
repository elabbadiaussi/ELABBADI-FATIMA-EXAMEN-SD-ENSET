import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Beneficiary, BeneficiaryRequest, ChatAnswer, Transfer, TransferRequest, TransferStatus } from './models';

/** Toutes les requetes passent par l'API Gateway. */
export const API_URL = 'http://localhost:8888';

@Injectable({ providedIn: 'root' })
export class BankService {
  private http = inject(HttpClient);

  // ---------- Beneficiaires ----------
  getBeneficiaries(keyword = ''): Observable<Beneficiary[]> {
    const params = keyword ? new HttpParams().set('keyword', keyword) : undefined;
    return this.http.get<Beneficiary[]>(`${API_URL}/queries/beneficiaries`, { params });
  }

  createBeneficiary(b: BeneficiaryRequest): Observable<string> {
    return this.http.post(`${API_URL}/commands/beneficiaries`, b, { responseType: 'text' });
  }

  deleteBeneficiary(id: string): Observable<string> {
    return this.http.delete(`${API_URL}/commands/beneficiaries/${id}`, { responseType: 'text' });
  }

  // ---------- Virements ----------
  getTransfers(status: TransferStatus | '' = ''): Observable<Transfer[]> {
    const params = status ? new HttpParams().set('status', status) : undefined;
    return this.http.get<Transfer[]>(`${API_URL}/queries/transfers`, { params });
  }

  createTransfer(t: TransferRequest): Observable<string> {
    return this.http.post(`${API_URL}/commands/transfers`, t, { responseType: 'text' });
  }

  changeStatus(id: string, action: 'execute' | 'reject' | 'cancel', reason = ''): Observable<string> {
    const params = reason ? new HttpParams().set('reason', reason) : undefined;
    return this.http.put(`${API_URL}/commands/transfers/${id}/${action}`, null, { params, responseType: 'text' });
  }

  // ---------- Assistant ----------
  ask(question: string): Observable<ChatAnswer> {
    return this.http.post<ChatAnswer>(`${API_URL}/chat/ask`, { question });
  }
}

/** Message d'erreur lisible : erreur metier du backend ({"error": "..."}) ou serveur injoignable. */
export function errorMessage(err: HttpErrorResponse): string {
  if (err.status === 0) {
    return `Serveur injoignable (${API_URL}). Vérifiez que la gateway et les micro-services sont démarrés.`;
  }
  let body = err.error;
  if (typeof body === 'string') {
    try { body = JSON.parse(body); } catch { return body || `Erreur ${err.status}`; }
  }
  const msg: string = body?.error ?? `Erreur ${err.status} : ${err.statusText}`;
  // retire le prefixe technique ajoute par Axon Server
  return msg.replace('An exception was thrown by the remote message handling component: ', '');
}
