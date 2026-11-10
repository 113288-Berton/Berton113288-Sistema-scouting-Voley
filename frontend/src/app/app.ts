import { DatePipe } from '@angular/common';
import { Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ApiStatus, ApiStatusService } from './core/api-status.service';

@Component({
  selector: 'app-root',
  imports: [DatePipe, RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly status = signal<ApiStatus | null>(null);
  protected readonly isLoading = signal(true);
  protected readonly hasError = signal(false);

  constructor(private readonly apiStatusService: ApiStatusService) {
    this.checkConnection();
  }

  protected checkConnection(): void {
    this.isLoading.set(true);
    this.hasError.set(false);
    this.apiStatusService.getStatus().subscribe({
      next: (status) => {
        this.status.set(status);
        this.isLoading.set(false);
      },
      error: () => {
        this.status.set(null);
        this.hasError.set(true);
        this.isLoading.set(false);
      },
    });
  }
}
