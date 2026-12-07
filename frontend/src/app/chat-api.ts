import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ChatAnswer } from './models';

@Injectable({ providedIn: 'root' })
export class ChatApi {
  private readonly http = inject(HttpClient);

  ask(message: string, beneficiaryId: string) {
    return this.http.post<ChatAnswer>('/api/chat', { message, beneficiaryId: beneficiaryId || null });
  }
}
