import { useEffect, useState } from 'react'
import {
    getCredit,
    getCreditRepaymentProgress,
    getCreditPayments,
    type Credit,
    type CreditRepaymentProgress,
    type CreditPayment,
} from '@/features/credit/creditApi'
import { ErrorState } from '@/components/states/ErrorState'
import { ApiError} from "@/api/ApiError.ts";
import { Spinner } from '@/components/ui/spinner'
import { CreditDetails} from "@/features/credit/components/CreditDetails.tsx";
import { CreditProgress} from "@/features/credit/components/CreditProgress.tsx";
import { CreditPaymentHistory} from "@/features/credit/components/CreditPaymentHistory.tsx";

export function CreditsPage() {
    const [credit, setCredit] = useState<Credit | null>(null)
    const [progress, setProgress] =
        useState<CreditRepaymentProgress | null>(null)
    const [payments, setPayments] = useState<CreditPayment[]>([])

    const [loading, setLoading] = useState(true)
    const [error, setError] = useState(false)
    const [retryCount, setRetryCount] = useState(0)

    useEffect(() => {
        let active = true
        async function loadCredit() {
            try {
                let creditData: Credit

                try {
                    creditData = await getCredit()
                } catch (error) {
                    if (error instanceof ApiError && error.status === 404) {
                        if (active) {
                            setCredit(null)
                            setProgress(null)
                            setPayments([])
                        }
                        return
                    }

                    throw error
                }

                const [progressData, paymentsData] = await Promise.all([
                    getCreditRepaymentProgress(),
                    getCreditPayments(),
                ])

                if (active) {
                    setCredit(creditData)
                    setProgress(progressData)
                    setPayments(paymentsData)
                }
            } catch {
                if (active) setError(true)
            } finally {
                if (active) setLoading(false)
            }
        }

        void loadCredit()

        return () => {
            active = false
        }
    }, [retryCount])

    function handleRetry() {
        setLoading(true)
        setError(false)
        setRetryCount((count) => count + 1)
    }

    if (loading) {
        return (
            <div className="flex min-h-[300px] flex-col items-center justify-center gap-3">
                <Spinner className="size-8" />
                <p className="text-sm text-muted-foreground">
                    Loading credits...
                </p>
            </div>
        )
    }

    if (error) {
        return (
            <ErrorState
                title="Unable to load credit information"
                message="Please try again later."
                onRetry={handleRetry}
            />
        )
    }

    if (!credit) {
        return <p>No credits available.</p>
    }

    return (
        <div className="space-y-6">
            <h1 className="text-2xl font-bold">Credits</h1>

            <CreditDetails credit={credit} />
            {progress && <CreditProgress progress={progress} />}
            <CreditPaymentHistory payments={payments} />
        </div>
    )
}