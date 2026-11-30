import {
    Card,
    CardContent,
    CardHeader,
    CardTitle,
} from '@/components/ui/card'
import {
    Table,
    TableBody,
    TableCell,
    TableHead,
    TableHeader,
    TableRow,
} from '@/components/ui/table'
import { formatMoney } from '@/utils/formatMoney'
import type { CreditPayment } from '../creditApi'
interface CreditPaymentHistoryProps {
    payments: CreditPayment[]
}
export function CreditPaymentHistory({
                                         payments,
                                     }: CreditPaymentHistoryProps) {
    return (
        <Card>
            <CardHeader>
                <CardTitle>Payment History</CardTitle>
            </CardHeader>
            <CardContent>
                {payments.length === 0 ? (
                    <p className="text-sm text-muted-foreground">
                        No payments recorded yet.
                    </p>
                ) : (
                    <Table>
                        <TableHeader>
                            <TableRow>
                                <TableHead>Date</TableHead>
                                <TableHead>Type</TableHead>
                                <TableHead>Source</TableHead>
                                <TableHead className="text-right">
                                    Principal
                                </TableHead>
                                <TableHead className="text-right">
                                    Interest
                                </TableHead>
                                <TableHead className="text-right">
                                    Total Amount
                                </TableHead>
                            </TableRow>
                        </TableHeader>
                        <TableBody>
                            {payments.map((payment) => (
                                <TableRow key={payment.id}>
                                    <TableCell>
                                        {payment.paymentDate}
                                    </TableCell>
                                    <TableCell>
                                        {payment.paymentType.replaceAll('', ' ')}
                                    </TableCell>
                                    <TableCell>
                                        {payment.paymentSource.replaceAll('', ' ')}
                                    </TableCell>
                                    <TableCell className="text-right">
                                        {formatMoney(payment.principalAmount, null)}
                                    </TableCell>
                                    <TableCell className="text-right">
                                        {formatMoney(payment.interestAmount, null)}
                                    </TableCell>
                                    <TableCell className="text-right font-medium">
                                        {formatMoney(payment.amount, null)}
                                    </TableCell>
                                </TableRow>
                            ))}
                        </TableBody>
                    </Table>
                )}
            </CardContent>
        </Card>
    )
}