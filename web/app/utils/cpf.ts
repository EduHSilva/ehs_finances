/** CPF pt-BR: normalização, máscara e validação dos dígitos verificadores. */
export function cpfDigits(value: string): string {
  return (value || '').replace(/\D/g, '')
}

export function normalizeCpf(value: string): string {
  return cpfDigits(value).slice(0, 11)
}

export function formatCpf(value: string): string {
  const d = normalizeCpf(value)
  if (d.length <= 3) return d
  if (d.length <= 6) return `${d.slice(0, 3)}.${d.slice(3)}`
  if (d.length <= 9) return `${d.slice(0, 3)}.${d.slice(3, 6)}.${d.slice(6)}`
  return `${d.slice(0, 3)}.${d.slice(3, 6)}.${d.slice(6, 9)}-${d.slice(9)}`
}

export function isValidCpf(value: string): boolean {
  const d = cpfDigits(value)
  if (d.length !== 11 || /^(\d)\1{10}$/.test(d)) return false
  const checkDigit = (length: number) => {
    let sum = 0
    for (let i = 0; i < length; i++) {
      sum += Number(d[i]) * (length + 1 - i)
    }
    const rest = sum % 11
    return rest < 2 ? 0 : 11 - rest
  }
  return Number(d[9]) === checkDigit(9) && Number(d[10]) === checkDigit(10)
}
