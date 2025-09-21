import { ComponentFixture, TestBed } from '@angular/core/testing';

import { EmbededSignupComponent } from './embeded-signup.component';

describe('EmbededSignupComponent', () => {
  let component: EmbededSignupComponent;
  let fixture: ComponentFixture<EmbededSignupComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EmbededSignupComponent]
    })
    .compileComponents();
    
    fixture = TestBed.createComponent(EmbededSignupComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
