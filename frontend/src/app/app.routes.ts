import { Routes } from '@angular/router';
import { BeneficiariesPage } from './pages/beneficiaries/beneficiaries';
import { TransfersPage } from './pages/transfers/transfers';
import { ChatPage } from './pages/chat/chat';

export const routes: Routes = [
  { path: '', redirectTo: 'beneficiaries', pathMatch: 'full' },
  { path: 'beneficiaries', component: BeneficiariesPage, title: 'Bénéficiaires' },
  { path: 'transfers', component: TransfersPage, title: 'Virements' },
  { path: 'chat', component: ChatPage, title: 'Assistant' },
  { path: '**', redirectTo: 'beneficiaries' }
];
