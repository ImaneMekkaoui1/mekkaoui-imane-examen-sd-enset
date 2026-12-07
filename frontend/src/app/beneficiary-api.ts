import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Accepted, Beneficiary, BeneficiaryDraft } from './models';

@Injectable({ providedIn: 'root' })
export class BeneficiaryApi {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/beneficiaries';

  all() { return this.http.get<Beneficiary[]>(this.url); }
  byId(id: string) { return this.http.get<Beneficiary>(`${this.url}/${encodeURIComponent(id)}`); }
  create(draft: BeneficiaryDraft) { return this.http.post<Accepted>(this.url, draft); }
}
