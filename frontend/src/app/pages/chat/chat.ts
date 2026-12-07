import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { BankService, errorMessage } from '../../core/bank.service';

interface Message {
  from: 'user' | 'bot';
  text: string;
}

@Component({
  selector: 'app-chat',
  imports: [FormsModule],
  templateUrl: './chat.html'
})
export class ChatPage {
  private bank = inject(BankService);

  messages = signal<Message[]>([
    { from: 'bot', text: 'Bonjour ! Je suis votre assistant bancaire. Posez-moi une question sur vos bénéficiaires ou vos virements.' }
  ]);
  thinking = signal(false);
  question = '';

  suggestions = [
    'Quels sont mes bénéficiaires ?',
    'Quels virements sont en attente ?',
    'Quel est le montant total des virements exécutés ?'
  ];

  send(q: string = this.question): void {
    const text = q.trim();
    if (!text || this.thinking()) return;
    this.messages.update(m => [...m, { from: 'user', text }]);
    this.question = '';
    this.thinking.set(true);
    this.bank.ask(text).subscribe({
      next: r => {
        this.messages.update(m => [...m, { from: 'bot', text: r.answer }]);
        this.thinking.set(false);
      },
      error: err => {
        this.messages.update(m => [...m, { from: 'bot', text: 'Erreur : ' + errorMessage(err) }]);
        this.thinking.set(false);
      }
    });
  }
}
