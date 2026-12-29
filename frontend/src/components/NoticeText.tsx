/**
 * Texto del aviso de privacidad: los párrafos vienen separados por una línea vacía. El último es la leyenda
 * oficial de la Agencia (Resolución AAIP 14/2018): va aparte y más chica, pero tiene que estar.
 */
export function NoticeText({ text }: { text: string }) {
  const paragraphs = text.split('\n\n')
  const legend = paragraphs.pop()
  return (
    <div className="space-y-3">
      {paragraphs.map((paragraph) => (
        <p key={paragraph}>{paragraph}</p>
      ))}
      <p className="border-t border-neutral-300 pt-3 text-xs text-neutral-600">{legend}</p>
    </div>
  )
}
