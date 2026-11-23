import { Product } from './product.model';

export interface ProductItem {
  id: string;
  productId: string;
  quantity: number;
  unitPrice: number;
  product?: Product;
}

export interface Order {
  id: string;
  date: string;
  state: string;
  productItems: ProductItem[];
}
