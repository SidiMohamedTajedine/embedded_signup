import { TestBed } from '@angular/core/testing';

import { EmbededSignupService } from './embeded-signup.service';

describe('EmbededSignupService', () => {
  let service: EmbededSignupService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(EmbededSignupService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
