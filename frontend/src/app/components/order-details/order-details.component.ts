import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Order } from '../../models/order.model';
import { OrderService } from '../../services/order.service';

@Component({
  selector: 'app-order-details',
  templateUrl: './order-details.component.html',
  styleUrl: './order-details.component.css'
})
export class OrderDetailsComponent implements OnInit {
  order?: Order;
  loading = true;
  error = '';

  constructor(private route: ActivatedRoute, private orderService: OrderService) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      this.error = 'Missing order identifier.';
      this.loading = false;
      return;
    }
    this.orderService.getOrderById(id).subscribe({
      next: (data) => {
        this.order = data;
        this.loading = false;
      },
      error: (err) => {
        this.error = err?.status === 403
          ? 'Access denied. The user role is required to view order details.'
          : 'Unable to load order details. Make sure order-service is running on port 8088.';
        this.loading = false;
      }
    });
  }

  total(): number {
    if (!this.order) {
      return 0;
    }
    return this.order.productItems.reduce((sum, item) => sum + (item.quantity * item.unitPrice), 0);
  }

  lineTotal(quantity: number, unitPrice: number): number {
    return quantity * unitPrice;
  }
}
