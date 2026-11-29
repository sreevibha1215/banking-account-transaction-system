import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { Home } from './home';

describe('Home', () => {

  let component: Home;
  let fixture: ComponentFixture<Home>;

  beforeEach(async () => {

    await TestBed.configureTestingModule({
      imports: [Home],
      providers: [provideRouter([])]
    }).compileComponents();

    fixture = TestBed.createComponent(Home);
    component = fixture.componentInstance;

    fixture.detectChanges();

  });

  it('should create', () => {

    expect(component).toBeTruthy();

  });

  it('should display the landing page headline', () => {

    const element: HTMLElement = fixture.nativeElement;

    expect(element.querySelector('h1')?.textContent)
      .toContain('financial world.');

  });

  it('should display the VELORA hero artwork', () => {

    const element: HTMLElement = fixture.nativeElement;

    const image = element.querySelector('.hero-visual img');

    expect(image?.getAttribute('src'))
      .toBe('/images/velora-hero.png');

  });

  it('should provide a link to the dashboard', () => {

    const element: HTMLElement = fixture.nativeElement;

    const link = element.querySelector('.explore-button');

    expect(link?.getAttribute('href'))
      .toBe('/dashboard');

  });

  it('should display three feature cards', () => {

    const element: HTMLElement = fixture.nativeElement;

    expect(element.querySelectorAll('.feature').length)
      .toBe(3);

  });

});