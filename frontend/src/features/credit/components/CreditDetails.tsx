import {
    Card,
    CardContent,
    CardHeader,
    CardTitle,
} from '@/components/ui/card'
import { formatMoney } from '@/utils/formatMoney'
import type { Credit } from '../creditApi'
interface CreditDetailsProps {
    credit: Credit
}
export function CreditDetails({ credit }: CreditDetailsProps) {
    const details = [
        {
            label: 'Principal Amount',
            value: formatMoney(credit.principalAmount, null),
        },
        {
            label: 'Annual Interest Rate',
            value: `${credit.annualInterestRate}%`,
},
    {
        label: 'Loan Term',
            value: `${credit.termMonths} months`,
    },
    {
        label: 'Monthly Payment',
            value: formatMoney(credit.monthlyPayment, null),
    },
    {
        label: 'Start Date',
            value: credit.startDate,
    },
    {
        label: 'Status',
            value: credit.status,
    },
]
    return (
    <Card>
        <CardHeader>
        <CardTitle>{credit.bankName}\</CardTitle>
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