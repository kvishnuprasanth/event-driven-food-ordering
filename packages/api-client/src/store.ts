import { getApiClient } from './axios';
import type { Store } from '@food-ordering/types';

export const storeApi = {
  list: () => getApiClient().get<Store[]>('/stores'),

  get: (id: string) => getApiClient().get<Store>(`/stores/${id}`),

  listByVendor: (vendorId: string) => getApiClient().get<Store[]>(`/stores/vendor/${vendorId}`),
};
