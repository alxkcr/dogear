const ISBN_13 = /^97[89]\d{10}$/;

export function isbnFromBarcode(data: string): string | null {
  if (!ISBN_13.test(data)) {
    return null;
  }
  const digits = [...data].map(Number);
  const sum = digits.slice(0, 12).reduce((total, digit, index) => total + digit * (index % 2 === 0 ? 1 : 3), 0);
  return (10 - (sum % 10)) % 10 === digits[12] ? data : null;
}
