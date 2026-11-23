import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Order } from '../../models/order.model';
import { OrderService } from '../../services/order.service';

@Component({
  selector: 'app-orders',
  templateUrl: './orders.component.html',
  styleUrl: './orders.component.css'
})
export class OrdersComponent implements OnInit {
  orders: Order[] = [];
  loading = true;
  error = '';

  constructor(private orderService: OrderService, private router: Router) {}

  ngOnInit(): void {
    this.orderService.getOrders().subscribe({
      next: (data) => {
        this.orders = data;
        this.loading = false;
      },
      error: (err) => {
        this.error = err?.status === 403
          ? 'Access denied. The user role is required to view orders.'
          : 'Unable to load orders. Make sure order-service is running on port 8088.';
        this.loading = false;
      }
    });
  }

  viewDetails(orderId: string): void {
    this.router.navigate(['/order-details', orderId]);
  }

  orderTotal(order: Order): number {
    return order.productItems.reduce((sum, item) => sum + (item.quantity * item.unitPrice), 0);
  }
}
