/** Texto del aviso de privacidad: los párrafos vienen separados por una línea vacía. */
export function NoticeText({ text }: { text: string }) {
  return (
    <div className="space-y-3">
      {text.split('\n\n').map((paragraph) => (
        <p key={paragraph}>{paragraph}</p>
      ))}
    </div>
  )
}
