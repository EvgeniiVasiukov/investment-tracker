import {
    Card,
    CardContent,
    CardHeader,
    CardTitle,
} from '@/components/ui/card'
import { formatMoney } from '@/utils/formatMoney'
import type { CreditRepaymentProgress } from '../creditApi'
interface CreditProgressProps {
    progress: CreditRepaymentProgress
}
export function CreditProgress({ progress }: CreditProgressProps) {
    const details = [
        {
            label: 'Outstanding Balance',
            value: formatMoney(progress.remainingPrincipal, null),
        },
        {
            label: 'Principal Paid',
            value: formatMoney(progress.totalPrincipalPaid, null),
        },
        {
            label: 'Interest Paid',
            value: formatMoney(progress.totalInterestPaid, null),
        },
        {
            label: 'Total Amount Paid',
            value: formatMoney(progress.totalAmountPaid, null),
        },
        {
            label: 'Remaining Payments',
            value: progress.remainingPayments,
        },
        {
            label: 'Repayment Progress',
            value: `${progress.repaymentPercentage.toFixed(2)}%`,
},
]
    return (
    <Card>
        <CardHeader>
        <CardTitle>Repayment Progress\</CardTitle>
        </CardHeader>
        <CardContent>
        <dl className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
        {details.map(({ label, value }) => (
            <div key={label}>
        <dt className="text-sm text-muted-foreground">
        {label}
        </dt>
        <dd className="text-lg font-semibold">
        {value}
        </dd>
        </div>
        ))}
        </dl>
        </CardContent>
</Card>
)
}