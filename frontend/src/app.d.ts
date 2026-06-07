declare global {
  namespace App {
    interface Locals {
      user: { email: string } | null;
    }
    interface PageData {
      user?: { email: string } | null;
    }
  }
}

export {};
