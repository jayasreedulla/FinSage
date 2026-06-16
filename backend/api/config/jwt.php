<?php
class JWT {
    private static $secret = '9a7c36a445dbe19e0789ad4db23db8d5300062a4f6cf7d8fe9e8e25d2ea99a0f'; // Matches the secret in FastAPI config

    public static function encode($payload, $expiry_seconds = 86400) {
        $payload['iat'] = time();
        $payload['exp'] = time() + $expiry_seconds;

        $header = json_encode(['typ' => 'JWT', 'alg' => 'HS256']);
        $base64UrlHeader = self::base64UrlEncode($header);
        $base64UrlPayload = self::base64UrlEncode(json_encode($payload));
        
        $signature = hash_hmac('sha256', $base64UrlHeader . "." . $base64UrlPayload, self::$secret, true);
        $base64UrlSignature = self::base64UrlEncode($signature);
        
        return $base64UrlHeader . "." . $base64UrlPayload . "." . $base64UrlSignature;
    }

    public static function decode($token) {
        $parts = explode('.', $token);
        if (count($parts) !== 3) {
            return null;
        }
        
        list($header, $payload, $signature) = $parts;
        
        $decodedSignature = self::base64UrlDecode($signature);
        $validSignature = hash_hmac('sha256', $header . "." . $payload, self::$secret, true);
        
        if (!hash_equals($validSignature, $decodedSignature)) {
            return null; // Invalid signature
        }
        
        $data = json_decode(self::base64UrlDecode($payload), true);
        
        // Check expiration
        if (isset($data['exp']) && $data['exp'] < time()) {
            return null; // Token expired
        }
        
        return $data;
    }

    private static function base64UrlEncode($data) {
        return str_replace(['+', '/', '='], ['-', '_', ''], base64_encode($data));
    }

    private static function base64UrlDecode($data) {
        $remainder = strlen($data) % 4;
        if ($remainder) {
            $padlen = 4 - $remainder;
            $data .= str_repeat('=', $padlen);
        }
        return base64_decode(str_replace(['-', '_'], ['+', '/'], $data));
    }
}
?>
