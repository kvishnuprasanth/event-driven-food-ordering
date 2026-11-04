import { getApiClient } from './axios';
import type { Product } from '@smartfood/types';

export const productApi = {
  listByStore: (storeId: string) => getApiClient().get<Product[]>(`/stores/${storeId}/products`),

  get: (id: string) => getApiClient().get<Product>(`/products/${id}`),
};
