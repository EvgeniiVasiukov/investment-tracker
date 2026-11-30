import { httpClient } from '@/api/httpClient'

export type CreditStatus = 'ACTIVE' | 'CLOSED'

export type CreditPaymentType =
    | 'REGULAR'
    | 'EARLY_PAYMENT'
    | 'OTHER'

export type CreditPaymentSource =
    | 'SALARY'
    | 'INVESTMENT_PROFIT'

export interface Credit {
    id: number
    bankName: string
    principalAmount: number
    annualInterestRate: number
    termMonths: number
    monthlyPayment: number
    startDate: string
    status: CreditStatus
    createdAt: string
    updatedAt: string
}

export interface CreditRepaymentProgress {
    remainingPrincipal: number
    totalPrincipalPaid: number
    totalInterestPaid: number
    totalAmountPaid: number
    remainingPayments: number
    repaymentPercentage: number
    creditStatus: CreditStatus
}

export interface CreditPayment {
    id: number
    amount: number
    principalAmount: number
    interestAmount: number
    paymentType: CreditPaymentType
    paymentSource: CreditPaymentSource
    paymentDate: string
}

export function getCredit(): Promise<Credit> {
    return httpClient.get<Credit>('/credits/me')
}

export function getCreditRepaymentProgress(): Promise<CreditRepaymentProgress> {
    return httpClient.get<CreditRepaymentProgress>('/credits/me/progress')
}

export function getCreditPayments(): Promise<CreditPayment[]> {
    return httpClient.get<CreditPayment[]>('/credits/me/payments')
}