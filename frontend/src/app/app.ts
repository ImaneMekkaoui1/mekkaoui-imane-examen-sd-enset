import { DecimalPipe, registerLocaleData } from '@angular/common';
import localeFr from '@angular/common/locales/fr';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, LOCALE_ID, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { BeneficiaryApi } from './beneficiary-api';
import { ChatApi } from './chat-api';
import { TransferApi } from './transfer-api';
import { Beneficiary, BeneficiaryDraft, personLabels, Status, statusLabels, Transfer, TransferAction, TransferDraft } from './models';
import { waitForProjection } from './projection';

registerLocaleData(localeFr);
type Section = 'dashboard' | 'beneficiaries' | 'transfers' | 'chat';
interface Message { role: 'user' | 'assistant'; text: string; tools?: string[]; }

const nextStatus: Record<TransferAction, Status> = {
  execute: 'EXECUTED', reject: 'REJECTED', cancel: 'CANCELED',
};

@Component({
  selector: 'app-root',
  imports: [FormsModule, DecimalPipe],
  providers: [{ provide: LOCALE_ID, useValue: 'fr' }],
  templateUrl: './app.html',
})
export class App {
  private readonly beneficiaryApi = inject(BeneficiaryApi);
  private readonly transferApi = inject(TransferApi);
  private readonly chatApi = inject(ChatApi);

  readonly navigation: { id: Section; label: string; icon: string }[] = [
    { id: 'dashboard', label: 'Tableau de bord', icon: '◫' },
    { id: 'beneficiaries', label: 'Bénéficiaires', icon: '♙' },
    { id: 'transfers', label: 'Virements', icon: '⇄' },
    { id: 'chat', label: 'Assistant', icon: '◇' },
  ];
  readonly statusKeys = Object.keys(statusLabels) as Status[];
  readonly statusLabels = statusLabels;
  readonly personLabels = personLabels;
  readonly section = signal<Section>('dashboard');
  readonly title = computed(() => this.navigation.find(item => item.id === this.section())?.label);
  readonly beneficiaries = signal<Beneficiary[]>([]);
  readonly transfers = signal<Transfer[]>([]);
  readonly selected = signal<Beneficiary | null>(null);
  readonly counts = computed(() => {
    const counts: Record<Status, number> = { PENDING: 0, EXECUTED: 0, REJECTED: 0, CANCELED: 0 };
    for (const transfer of this.transfers()) counts[transfer.status]++;
    return counts;
  });
  readonly error = signal('');
  readonly notice = signal('');
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly chatting = signal(false);
  readonly form = signal<'beneficiary' | 'transfer' | null>(null);
  readonly conversation = signal<Message[]>([]);
  beneficiary: BeneficiaryDraft = this.blankBeneficiary();
  transfer: TransferDraft = this.blankTransfer();
  selectedForChat = '';
  question = '';

  constructor() { void this.refresh(); }

  navigate(section: Section) {
    this.section.set(section);
    this.form.set(null);
    this.selected.set(null);
    this.clearFeedback();
  }

  async refresh() {
    if (this.loading()) return;
    this.loading.set(true);
    this.error.set('');
    try {
      const [beneficiaries, transfers] = await Promise.all([
        firstValueFrom(this.beneficiaryApi.all()),
        firstValueFrom(this.transferApi.all()),
      ]);
      this.beneficiaries.set(beneficiaries);
      this.transfers.set(transfers);
    } catch (error) {
      this.showError(error);
    } finally {
      this.loading.set(false);
    }
  }

  openForm(type: 'beneficiary' | 'transfer') {
    this.clearFeedback();
    this.selected.set(null);
    this.form.set(type);
    if (type === 'beneficiary') this.beneficiary = this.blankBeneficiary();
    else this.transfer = this.blankTransfer();
  }

  async viewBeneficiary(id: string) {
    this.clearFeedback();
    this.form.set(null);
    try {
      this.selected.set(await firstValueFrom(this.beneficiaryApi.byId(id)));
    } catch (error) {
      this.showError(error);
    }
  }

  assistedBeneficiary(id: string) {
    this.navigate('chat');
    this.selectedForChat = id;
  }

  async saveBeneficiary(form: NgForm) {
    if (form.invalid || this.saving()) return;
    await this.mutate(async () => {
      const { id } = await firstValueFrom(this.beneficiaryApi.create(this.beneficiary));
      this.form.set(null);
      return waitForProjection(() => firstValueFrom(this.beneficiaryApi.byId(id)), () => true);
    }, 'Bénéficiaire ajouté.');
  }

  async saveTransfer(form: NgForm) {
    if (form.invalid || this.saving()) return;
    await this.mutate(async () => {
      const { id } = await firstValueFrom(this.transferApi.create(this.transfer));
      this.form.set(null);
      return waitForProjection(() => firstValueFrom(this.transferApi.byId(id)), () => true);
    }, 'Virement enregistré.');
  }

  async transition(id: string, action: TransferAction) {
    if (this.saving()) return;
    await this.mutate(async () => {
      await firstValueFrom(this.transferApi.transition(id, action));
      return waitForProjection(() => firstValueFrom(this.transferApi.byId(id)),
        transfer => transfer.status === nextStatus[action]);
    }, 'État du virement mis à jour.');
  }

  async ask() {
    const message = this.question.trim();
    if (!message || this.chatting()) return;
    this.error.set('');
    this.question = '';
    this.chatting.set(true);
    this.conversation.update(history => [...history, { role: 'user', text: message }]);
    try {
      const { answer, tools } = await firstValueFrom(this.chatApi.ask(message, this.selectedForChat));
      this.conversation.update(history => [...history, { role: 'assistant', text: answer, tools }]);
    } catch (error) {
      this.showError(error);
    } finally {
      this.chatting.set(false);
    }
  }

  recipient(id: string) {
    const beneficiary = this.beneficiaries().find(item => item.id === id);
    return beneficiary ? `${beneficiary.firstName} ${beneficiary.lastName}` : id;
  }

  private async mutate(operation: () => Promise<unknown>, success: string) {
    this.clearFeedback();
    this.saving.set(true);
    try {
      const projected = await operation();
      this.notice.set(projected ? success : 'Commande acceptée. Actualisez dans quelques instants.');
      await this.refresh();
    } catch (error) {
      this.showError(error);
    } finally {
      this.saving.set(false);
    }
  }

  private showError(error: unknown) {
    const detail = error instanceof HttpErrorResponse ? error.error?.detail : undefined;
    this.error.set(typeof detail === 'string' ? detail : 'Service indisponible. Réessayez dans quelques instants.');
  }

  private clearFeedback() {
    this.error.set('');
    this.notice.set('');
  }

  private blankBeneficiary(): BeneficiaryDraft {
    return { firstName: '', lastName: '', rib: '', personType: 'PHYSICAL' };
  }

  private blankTransfer(): TransferDraft {
    const now = new Date();
    const local = new Date(now.getTime() - now.getTimezoneOffset() * 60_000);
    return { beneficiaryId: '', sourceAccountRib: '', amount: null, description: '',
      date: local.toISOString().slice(0, 10), transferType: 'NORMAL' };
  }
}
