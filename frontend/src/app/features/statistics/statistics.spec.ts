
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { StatisticsComponent } from './statistics';

describe('StatisticsComponent', () => {
  let component: StatisticsComponent;
  let fixture: ComponentFixture<StatisticsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [StatisticsComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(StatisticsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should have 12 months of revenue data', () => {
    expect(component.revenueStats.length).toBe(12);
  });

  it('should have 12 months of customer growth data', () => {
    expect(component.customerGrowth.length).toBe(12);
  });
});
