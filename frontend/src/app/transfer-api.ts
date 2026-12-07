import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Accepted, Transfer, TransferAction, TransferDraft } from './models';

@Injectable({ providedIn: 'root' })
export class TransferApi {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/transfers';

  all() { return this.http.get<Transfer[]>(this.url); }
  byId(id: string) { return this.http.get<Transfer>(`${this.url}/${encodeURIComponent(id)}`); }
  create(draft: TransferDraft) { return this.http.post<Accepted>(this.url, draft); }
  transition(id: string, action: TransferAction) {
    return this.http.post<Accepted>(`${this.url}/${encodeURIComponent(id)}/${action}`, {});
  }
}
