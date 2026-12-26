#define ATLAS_COLS 16.0
#define ATLAS_ROWS 3.0
#define ATLAS_CELL 104.0
#define ATLAS_EM 64.0
#define ATLAS_SPREAD 8.0
const vec3 CHARS[59] = vec3[59](
    vec3(0.0, 0.5000, 1.0000),
    vec3(1.0, 0.5000, 1.0000),
    vec3(2.0, 1.5000, 1.0000),
    vec3(3.0, 2.5000, 1.0000),
    vec3(4.0, 0.5000, 1.0000),
    vec3(5.0, 1.5000, 1.0000),
    vec3(6.0, 2.5000, 1.0000),
    vec3(7.0, 3.5000, 1.0000),
    vec3(1.0, 0.5000, 1.0000),
    vec3(2.0, 0.5000, 1.0000),
    vec3(3.0, 1.5000, 1.0000),
    vec3(1.0, 0.5000, 1.0000),
    vec3(2.0, 1.5000, 1.0000),
    vec3(3.0, 2.5000, 1.0000),
    vec3(8.0, 0.5000, 1.0000),
    vec3(9.0, 1.5000, 1.0000),
    vec3(10.0, 2.5000, 1.0000),
    vec3(11.0, 3.5000, 1.0000),
    vec3(12.0, 0.5000, 1.0000),
    vec3(1.0, 0.5000, 1.0000),
    vec3(2.0, 1.5000, 1.0000),
    vec3(3.0, 2.5000, 1.0000),
    vec3(13.0, 3.5000, 1.0000),
    vec3(8.0, 4.5000, 1.0000),
    vec3(9.0, 5.5000, 1.0000),
    vec3(14.0, 6.5000, 1.0000),
    vec3(15.0, 7.5000, 1.0000),
    vec3(16.0, 8.5000, 1.0000),
    vec3(1.0, 0.5000, 1.0000),
    vec3(2.0, 1.5000, 1.0000),
    vec3(3.0, 2.5000, 1.0000),
    vec3(17.0, 3.5000, 1.0000),
    vec3(18.0, 4.5000, 1.0000),
    vec3(10.0, 5.5000, 1.0000),
    vec3(11.0, 6.5000, 1.0000),
    vec3(19.0, 0.5000, 1.0000),
    vec3(20.0, 0.5000, 1.0000),
    vec3(21.0, 0.5000, 1.0000),
    vec3(22.0, 1.5000, 1.0000),
    vec3(23.0, 0.5000, 1.0000),
    vec3(24.0, 1.5000, 1.0000),
    vec3(19.0, 0.5000, 1.0000),
    vec3(20.0, 1.5000, 1.0000),
    vec3(25.0, 0.5000, 1.0000),
    vec3(26.0, 1.5000, 1.0000),
    vec3(27.0, 2.5000, 1.0000),
    vec3(28.0, 3.5000, 1.0000),
    vec3(29.0, 0.5000, 1.0000),
    vec3(30.0, 1.5000, 1.0000),
    vec3(6.0, 2.5000, 1.0000),
    vec3(7.0, 3.5000, 1.0000),
    vec3(25.0, 0.5000, 1.0000),
    vec3(26.0, 1.5000, 1.0000),
    vec3(27.0, 2.5000, 1.0000),
    vec3(28.0, 3.5000, 1.0000),
    vec3(31.0, 4.5000, 1.0000),
    vec3(32.0, 5.5000, 1.0000),
    vec3(33.0, 6.5000, 1.0000),
    vec3(34.0, 7.5000, 1.0000)
);
#define G_CHOUON -1.0
#define SCRAMBLE_N 34
const float SCRAMBLE_SET[34] = float[34](0.0, 1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0, 9.0, 10.0, 11.0, 12.0, 13.0, 14.0, 15.0, 16.0, 17.0, 18.0, 19.0, 20.0, 21.0, 22.0, 23.0, 24.0, 25.0, 26.0, 27.0, 28.0, 29.0, 30.0, 32.0, 33.0, 34.0);
#define T_KOKU ivec2(0, 1)
#define W_KOKU 1.0000
#define T_DAIKENJA ivec2(1, 3)
#define W_DAIKENJA 3.0000
#define T_UNIQUE ivec2(4, 4)
#define W_UNIQUE 4.0000
#define T_GREAT ivec2(8, 1)
#define W_GREAT 1.0000
#define T_SAGE ivec2(9, 2)
#define W_SAGE 2.0000
#define T_REQ1 ivec2(11, 3)
#define W_REQ1 3.0000
#define T_REQ2 ivec2(14, 4)
#define W_REQ2 4.0000
#define T_RYO ivec2(18, 1)
#define W_RYO 1.0000
#define T_JURI ivec2(19, 9)
#define W_JURI 9.0000
#define T_CHOUSEN ivec2(28, 7)
#define W_CHOUSEN 7.0000
#define T_SHIPPAI1 ivec2(35, 1)
#define W_SHIPPAI1 1.0000
#define T_SHIPPAI2 ivec2(36, 1)
#define W_SHIPPAI2 1.0000
#define T_SAIDO ivec2(37, 2)
#define W_SAIDO 2.0000
#define T_JIKKOU ivec2(39, 2)
#define W_JIKKOU 2.0000
#define T_FAILURE ivec2(41, 2)
#define W_FAILURE 2.0000
#define T_CHIE ivec2(43, 4)
#define W_CHIE 4.0000
#define T_ULTIMATE ivec2(47, 4)
#define W_ULTIMATE 4.0000
#define T_LORD ivec2(51, 8)
#define W_LORD 8.0000
