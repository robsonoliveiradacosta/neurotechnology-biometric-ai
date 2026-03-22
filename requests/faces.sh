#!/usr/bin/env bash
# Requisições HTTPie para FaceResource (/v1/faces)
# Uso: ./requests/faces.sh <comando> [arquivo_imagem]
# Exemplos:
#   ./requests/faces.sh enroll foto.jpg
#   ./requests/faces.sh enroll  # usa imagem de exemplo

BASE_URL="${BASE_URL:-http://localhost:8080}"

enroll() {
    local image="${1:?Informe o caminho da imagem: ./requests/faces.sh enroll <arquivo>}"
    http --form POST "$BASE_URL/v1/faces/enroll" \
        image@"$image"
}

detect_facial_features() {
    local image="${1:?Informe o caminho da imagem: ./requests/faces.sh detect-facial-features <arquivo>}"
    http --form POST "$BASE_URL/v1/faces/detect-facial-features" \
        image@"$image"
}

case "${1:-}" in
    enroll) enroll "$2" ;;
    detect-facial-features) detect_facial_features "$2" ;;
    *)
        echo "Comandos disponíveis:"
        echo "  enroll <arquivo>                 Enrolls a face image (multipart/form-data)"
        echo "  detect-facial-features <arquivo> Detects facial features from an image (multipart/form-data)"
        ;;
esac
