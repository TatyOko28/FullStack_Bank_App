import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';

import { Submission } from './submission';
import { ToastService } from './toast.service';

describe('Submission', () => {
  let submission: Submission;
  const keys: string[] = [];
  const failure = (status: number, code?: string) =>
    throwError(() => new HttpErrorResponse({ status, error: { detail: 'refus', code } }));

  beforeEach(() => {
    keys.length = 0;
    submission = TestBed.runInInjectionContext(() => new Submission());
  });

  const send = (payload: unknown, response: ReturnType<typeof failure>) =>
    submission.run(payload, (key) => {
      keys.push(key);
      return response;
    });

  it('garde la même clé après une panne : réessayer ne paie pas deux fois', async () => {
    await send({ amount: 50 }, failure(0));
    await send({ amount: 50 }, failure(503));
    await send({ amount: 50 }, failure(409, 'CONCURRENT_UPDATE'));
    await send({ amount: 50 }, of() as never);
    expect(new Set(keys).size).toBe(1);
  });

  it('change de clé si la saisie change', async () => {
    await send({ amount: 50 }, failure(0));
    await send({ amount: 60 }, failure(0));
    expect(keys[0]).not.toBe(keys[1]);
  });

  it('change de clé après un refus définitif ou un succès', async () => {
    await send({ amount: 50 }, failure(422));
    await send({ amount: 50 }, of(null) as never);
    await send({ amount: 50 }, of(null) as never);
    expect(new Set(keys).size).toBe(3);
  });

  it('ignore un double clic', async () => {
    const response = new Subject<string>();
    let calls = 0;
    const call = () => submission.run('x', () => {
      calls++;
      return response;
    });
    const first = call();
    await call();
    expect(submission.pending()).toBe(true);
    response.next('ok');
    await first;
    expect(calls).toBe(1);
    expect(submission.pending()).toBe(false);
  });

  it('affiche le message du serveur', async () => {
    await send({}, failure(422));
    expect(TestBed.inject(ToastService).toasts().at(-1)?.message).toBe('refus');
  });
});
