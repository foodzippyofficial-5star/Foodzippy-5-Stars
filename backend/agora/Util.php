<?php

class Util
{
    public static function packString($value)
    {
        $value = (string)$value;
        return self::packUint16(strlen($value)) . $value;
    }

    public static function unpackString(&$data)
    {
        $len = self::unpackUint16($data);
        $value = substr($data, 0, $len);
        $data = substr($data, $len);
        return $value;
    }

    public static function packUint16($value)
    {
        return pack('v', intval($value));
    }

    public static function unpackUint16(&$data)
    {
        $arr = unpack('v', substr($data, 0, 2));
        $data = substr($data, 2);
        return intval($arr[1]);
    }

    public static function packInt16($value)
    {
        return pack('s', intval($value));
    }

    public static function unpackInt16(&$data)
    {
        $arr = unpack('s', substr($data, 0, 2));
        $data = substr($data, 2);
        return intval($arr[1]);
    }

    public static function packUint32($value)
    {
        return pack('V', intval($value));
    }

    public static function unpackUint32(&$data)
    {
        $arr = unpack('V', substr($data, 0, 4));
        $data = substr($data, 4);
        return intval($arr[1]);
    }

    public static function packMapUint32($map)
    {
        if(!is_array($map)) {
            $map = array();
        }

        $data = self::packUint16(count($map));
        ksort($map);
        foreach($map as $key => $value) {
            $data .= self::packUint16($key);
            $data .= self::packUint32($value);
        }
        return $data;
    }

    public static function unpackMapUint32(&$data)
    {
        $len = self::unpackUint16($data);
        $map = array();
        for($i = 0; $i < $len; $i++) {
            $key = self::unpackUint16($data);
            $value = self::unpackUint32($data);
            $map[$key] = $value;
        }
        return $map;
    }
}
