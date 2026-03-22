# Matching Threshold

## Configuração

```properties
biometric.matching.threshold=48
```

Aplicado via `NBiometricClient.setMatchingThreshold()` antes de cada operação de identificação. O servidor Neurotec filtra os resultados — apenas matches com score ≥ threshold são retornados em `subject.getMatchingResults()`.

O valor padrão **48** corresponde ao FAR de 0.1% do SDK Neurotec.

---

## FAR e FRR

Aumentar o threshold tem impactos opostos em dois tipos de erro biométrico:

**FAR — False Accept Rate (falsa aceitação)**
O sistema aceita alguém que não deveria. Aumentar o threshold **reduz** o FAR — matches de score baixo deixam de ser retornados, então impostores são rejeitados com mais frequência.

**FRR — False Reject Rate (falsa rejeição)**
O sistema rejeita alguém que deveria aceitar. Aumentar o threshold **aumenta** o FRR — pessoas legítimas com match razoável (foto em ângulo diferente, iluminação ruim) passam a ficar abaixo do corte e não aparecem nos resultados.

### Relação inversa

```
Threshold baixo  →  FAR alto  /  FRR baixo   (sistema permissivo)
Threshold alto   →  FAR baixo /  FRR alto    (sistema restritivo)
```

---

## Referência de scores e níveis (`MatchLevel`)

O score retornado pelo SDK Neurotec varia de **0 a 65535**.

| Score   | `MatchLevel`      | Descrição                                          |
|---------|-------------------|----------------------------------------------------|
| 0–47    | BELOW_THRESHOLD   | Abaixo do threshold — não retornado como match     |
| 48–99   | WEAK              | Match fraco, possível falso positivo               |
| 100–199 | FAIR              | Match razoável                                     |
| 200–499 | GOOD              | Match bom                                          |
| 500+    | STRONG            | Match muito forte / fotos muito semelhantes        |

A classificação por `MatchLevel` é independente do threshold — ela categoriza o score do que foi retornado. Se o threshold for configurado para 200, os níveis `WEAK` e `FAIR` nunca aparecerão nos resultados pois esses scores já foram descartados pelo servidor.

---

## Recomendações por cenário

| Cenário | Threshold recomendado | Motivo |
|---|---|---|
| Controle de acesso físico | Alto (200–500+) | Falsa rejeição é preferível à falsa aceitação |
| Busca forense / investigação | Baixo (48–100) | Preferível retornar candidatos a perder um match real |
| Enroll com muitas fotos e alta qualidade | Pode subir | Template robusto → scores naturalmente mais altos |
| Fotos de câmera de baixa resolução | Deve baixar | Scores naturalmente mais baixos mesmo para a pessoa correta |

---

## Impacto do enroll com múltiplas fotos

Quando o enroll é feito com múltiplas fotos, o Neurotec funde as características de todas as imagens em um único template composto. Isso torna o template mais robusto a variações de ângulo, iluminação e expressão, elevando o score nas identificações futuras — o que permite usar um threshold mais alto sem aumentar o FRR.
