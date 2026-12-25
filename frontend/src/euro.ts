// 400 -> "€400.00"
export function euro(value: number | null) {
    if (value === null) {
        return '-'
    }
    return value.toLocaleString('en-IE', { style: 'currency', currency: 'EUR' })
}