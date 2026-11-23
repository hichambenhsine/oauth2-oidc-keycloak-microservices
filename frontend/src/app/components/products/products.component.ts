import { Component, OnInit } from '@angular/core';
import { Product } from '../../models/product.model';
import { InventoryService } from '../../services/inventory.service';

@Component({
  selector: 'app-products',
  templateUrl: './products.component.html',
  styleUrl: './products.component.css'
})
export class ProductsComponent implements OnInit {
  products: Product[] = [];
  loading = true;
  error = '';

  constructor(private inventoryService: InventoryService) {}

  ngOnInit(): void {
    this.inventoryService.getProducts().subscribe({
      next: (data) => {
        this.products = data;
        this.loading = false;
      },
      error: (err) => {
        this.error = err?.status === 403
          ? 'Access denied. The admin role is required to view products.'
          : 'Unable to load products. Make sure inventory-service is running on port 8087.';
        this.loading = false;
      }
    });
  }
}
