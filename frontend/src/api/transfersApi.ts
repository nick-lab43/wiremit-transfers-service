export type TransferStatus = 'PENDING' | 'PAID' | 'FAILED' | 'CANCELLED';

export interface Transfer {
  id: number;
  customerId: number;
  recipientId: number;
  amount: number;
  fee: number;
  total: number;
  status: TransferStatus;
  createdAt: string;
}

export interface CreateTransferPayload {
  customerId: number;
  recipientId: number;
  amount: number;
}

const API_BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080';

async function handleResponse<T>(response: Response): Promise<T> {
  if (!response.ok) {
    let errorMessage = `Request failed (${response.status})`;
    try {
      const errorBody = await response.json();
      if (errorBody?.message) {
        errorMessage = errorBody.message;
      }
    } catch {
      // Fallback to HTTP status message if body is not JSON
    }
    throw new Error(errorMessage);
  }
  return response.json() as Promise<T>;
}

export const transfersApi = {
  async checkHealth(): Promise<boolean> {
    try {
      const res = await fetch(`${API_BASE_URL}/health`);
      if (!res.ok) return false;
      const data = await res.json();
      return data.status === 'ok';
    } catch {
      return false;
    }
  },

  async getCustomerTransfers(
    customerId: number,
    status?: TransferStatus | 'ALL'
  ): Promise<Transfer[]> {
    const url = new URL(`${API_BASE_URL}/customers/${customerId}/transfers`);
    if (status && status !== 'ALL') {
      url.searchParams.set('status', status);
    }
    const res = await fetch(url.toString());
    return handleResponse<Transfer[]>(res);
  },

  async createTransfer(payload: CreateTransferPayload): Promise<Transfer> {
    const res = await fetch(`${API_BASE_URL}/transfers`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    });
    return handleResponse<Transfer>(res);
  },

  async cancelTransfer(transferId: number): Promise<Transfer> {
    const res = await fetch(`${API_BASE_URL}/transfers/${transferId}/cancel`, {
      method: 'PATCH',
    });
    return handleResponse<Transfer>(res);
  },
};