import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import {
  provideHttpClientTesting
} from '@angular/common/http/testing';

import { App } from './app';
import { routes } from './app.routes';

describe('App', () => {

  beforeEach(async () => {

    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter(routes),
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

  });

  it('should create the application', () => {

    const fixture = TestBed.createComponent(App);

    expect(fixture.componentInstance).toBeTruthy();

  });

  it('should display VELORA branding', () => {

    const fixture = TestBed.createComponent(App);

    fixture.detectChanges();

    const element: HTMLElement = fixture.nativeElement;

    expect(element.querySelector('.brand-name')?.textContent)
      .toContain('VELORA');

  });

  it('should hide the sidebar on the landing page', async () => {

    const fixture = TestBed.createComponent(App);
    const router = TestBed.inject(Router);

    fixture.detectChanges();

    await router.navigateByUrl('/');
    await fixture.whenStable();

    fixture.detectChanges();

    const element: HTMLElement = fixture.nativeElement;

    expect(element.querySelector('.sidebar'))
      .toBeNull();

    expect(element.querySelector('.header-cta'))
      .not.toBeNull();

  });

  it('should display six navigation links on the dashboard', async () => {

    const fixture = TestBed.createComponent(App);
    const router = TestBed.inject(Router);

    fixture.detectChanges();

    await router.navigateByUrl('/dashboard');
    await fixture.whenStable();

    fixture.detectChanges();

    const element: HTMLElement = fixture.nativeElement;

    expect(element.querySelectorAll('.sidebar a').length)
      .toBe(6);

  });

  it('should return to the landing page from the dashboard', async () => {

    const fixture = TestBed.createComponent(App);
    const router = TestBed.inject(Router);

    fixture.detectChanges();

    await router.navigateByUrl('/dashboard');
    await fixture.whenStable();

    fixture.detectChanges();

    expect(fixture.componentInstance.isHomePage())
      .toBe(false);

    await router.navigateByUrl('/');
    await fixture.whenStable();

    fixture.detectChanges();

    expect(fixture.componentInstance.isHomePage())
      .toBe(true);

    const element: HTMLElement = fixture.nativeElement;

    expect(element.querySelector('.sidebar'))
      .toBeNull();

  });

});