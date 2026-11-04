// Mirrors backend ProductResponse record
export interface Product {
  id: string;
  name: string;
  description: string;
  price: number;
  available: boolean;
  storeId: string;
  storeName: string;
}
